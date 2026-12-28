package com.example.tamo.ai

import com.example.tamo.ui.CoachChatTurn
import com.example.tamo.ui.LocalGgufBridge
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicLong

object AndroidLlamaGgufBridge : LocalGgufBridge {
    private val libraryLoaded: Boolean = runCatching {
        System.loadLibrary("tamo_llama")
        true
    }.getOrDefault(false)

    private val nextRequestId = AtomicLong(0L)
    private val activeRequestId = AtomicLong(0L)

    override val isAvailable: Boolean
        get() = libraryLoaded

    private val optimalThreads: Int
        get() = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

    override fun generate(modelPath: String, systemPrompt: String, userPrompt: String): String? {
        return generateStream(
            modelPath = modelPath,
            systemPrompt = systemPrompt,
            history = emptyList(),
            userPrompt = userPrompt,
            onToken = {}
        )
    }

    override fun generateStream(
        modelPath: String,
        systemPrompt: String,
        history: List<CoachChatTurn>,
        userPrompt: String,
        onToken: (String) -> Unit
    ): String? {
        if (!libraryLoaded) return null
        val file = File(modelPath)
        if (!file.exists() || !file.isFile || file.length() < 1_000_000L) return null

        val reqId = nextRequestId.incrementAndGet()
        activeRequestId.set(reqId)

        val roles = ArrayList<String>(history.size + 2)
        val contents = ArrayList<String>(history.size + 2)
        roles.add("system")
        contents.add(systemPrompt)
        for (turn in history) {
            val r = if (turn.role == "assistant") "assistant" else "user"
            val c = turn.content.trim()
            if (c.isNotEmpty()) {
                roles.add(r)
                contents.add(c)
            }
        }
        roles.add("user")
        contents.add(userPrompt)

        val buffer = ByteArrayOutputStream()
        var lastLength = 0
        val sink = object : TokenSink {
            override fun onChunk(bytes: ByteArray) {
                if (bytes.isEmpty()) return
                buffer.write(bytes)
                val decoded = buffer.toString(Charsets.UTF_8.name())
                if (decoded.length > lastLength && !decoded.endsWith("\uFFFD")) {
                    val delta = decoded.substring(lastLength)
                    lastLength = decoded.length
                    if (delta.isNotEmpty()) onToken(delta)
                }
            }
        }

        return runCatching {
            val nativeResult = nativeGenerateStream(
                path = file.absolutePath,
                roles = roles.toTypedArray(),
                contents = contents.toTypedArray(),
                maxTokens = 160,
                nThreads = optimalThreads,
                requestId = reqId,
                callback = sink
            )
            val buffered = buffer.toString(Charsets.UTF_8.name())
            if (buffered.length > lastLength) {
                val delta = buffered.substring(lastLength)
                if (delta.isNotEmpty()) onToken(delta)
            }
            (buffered.ifBlank { nativeResult ?: "" }).trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    override fun cancel() {
        if (!libraryLoaded) return
        val reqId = activeRequestId.get()
        if (reqId > 0L) {
            runCatching { nativeCancel(reqId) }
        }
    }

    fun preload(modelPath: String): Boolean {
        if (!libraryLoaded) return false
        val file = File(modelPath)
        if (!file.exists() || !file.isFile) return false
        return runCatching { nativeLoadModel(file.absolutePath, optimalThreads) }.getOrDefault(false)
    }

    fun unload() {
        if (libraryLoaded) runCatching { nativeUnload() }
    }

    fun unloadIfIdle() {
        if (libraryLoaded) runCatching { nativeUnloadIfIdle() }
    }

    private interface TokenSink {
        fun onChunk(bytes: ByteArray)
    }

    private external fun nativeLoadModel(path: String, nThreads: Int): Boolean
    private external fun nativeCancel(requestId: Long)
    private external fun nativeGenerate(
        path: String,
        systemPrompt: String,
        userPrompt: String,
        maxTokens: Int,
        nThreads: Int
    ): String?
    private external fun nativeGenerateStream(
        path: String,
        roles: Array<String>,
        contents: Array<String>,
        maxTokens: Int,
        nThreads: Int,
        requestId: Long,
        callback: TokenSink
    ): String?
    private external fun nativeUnload()
    private external fun nativeUnloadIfIdle()
}
