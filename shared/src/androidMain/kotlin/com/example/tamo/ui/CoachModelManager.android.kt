package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

internal fun verifyGgufIntegrity(
    file: File,
    expectedBytes: Long = 0L,
    expectedSha256: String = ""
): Boolean {
    if (!file.exists() || !file.isFile || file.length() < 1_000_000L) return false
    if (expectedBytes > 0L && file.length() != expectedBytes) return false
    val magicOk = runCatching {
        file.inputStream().use { ins ->
            val hdr = ByteArray(4)
            ins.read(hdr) == 4 &&
                hdr[0] == 'G'.code.toByte() &&
                hdr[1] == 'G'.code.toByte() &&
                hdr[2] == 'U'.code.toByte() &&
                hdr[3] == 'F'.code.toByte()
        }
    }.getOrDefault(false)
    if (!magicOk) return false
    if (expectedSha256.isNotBlank()) {
        val actual = runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { ins ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val r = ins.read(buf)
                    if (r < 0) break
                    md.update(buf, 0, r)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull() ?: return false
        if (!actual.equals(expectedSha256.trim(), ignoreCase = true)) return false
    }
    return true
}

@Composable
internal actual fun rememberCoachModelManager(): CoachModelManager {
    val context = LocalContext.current.applicationContext
    val modelsDir = remember(context) { File(context.filesDir, "models").apply { mkdirs() } }
    val bundledAssets by produceState<Set<String>>(emptySet(), context) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.list("models")?.toSet() ?: emptySet() }.getOrDefault(emptySet())
        }
    }
    val scope = rememberCoroutineScope()

    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var statusMessage by remember { mutableStateOf("") }
    var version by remember { mutableIntStateOf(0) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose { activeJob?.cancel() }
    }

    return remember(modelsDir, bundledAssets, downloadingId, downloadProgress, statusMessage, version) {
        object : CoachModelManager {
            override val supported: Boolean = true
            override val downloadingId: String? = downloadingId
            override val downloadProgress: Float = downloadProgress
            override val statusMessage: String = statusMessage

            override fun modelPathIfDownloaded(spec: CoachModelSpec): String? {
                val f = File(modelsDir, spec.fileName)
                return if (verifyGgufIntegrity(f, spec.expectedBytes, spec.expectedSha256)) f.absolutePath else null
            }

            override fun hasBundledModel(spec: CoachModelSpec): Boolean = spec.fileName in bundledAssets

            override fun prepareBundledModel(spec: CoachModelSpec, onReady: (String?) -> Unit) {
                if (downloadingId != null) {
                    onReady(null)
                    return
                }
                downloadingId = spec.id
                downloadProgress = 0f
                statusMessage = "Preparing built-in ${spec.label}…"
                activeJob = scope.launch {
                    val existing = withContext(Dispatchers.IO) { modelPathIfDownloaded(spec) }
                    if (existing != null) {
                        downloadingId = null
                        downloadProgress = 1f
                        statusMessage = "${spec.label} ready"
                        onReady(existing)
                        return@launch
                    }
                    if (!hasBundledModel(spec)) {
                        downloadingId = null
                        downloadProgress = 0f
                        statusMessage = ""
                        onReady(null)
                        return@launch
                    }
                    val path = withContext(Dispatchers.IO) {
                        val target = File(modelsDir, spec.fileName)
                        val tmp = File(modelsDir, "${spec.fileName}.tmp")
                        runCatching {
                            context.assets.open("models/${spec.fileName}").use { input ->
                                tmp.outputStream().use { out ->
                                    val buf = ByteArray(128 * 1024)
                                    while (true) {
                                        val read = input.read(buf)
                                        if (read < 0) break
                                        out.write(buf, 0, read)
                                    }
                                }
                            }
                            if (target.exists()) target.delete()
                            if (!tmp.renameTo(target)) {
                                tmp.copyTo(target, overwrite = true)
                                tmp.delete()
                            }
                            target.absolutePath
                        }.onFailure { err ->
                            tmp.delete()
                            if (err is CancellationException) throw err
                        }.getOrNull()
                    }
                    downloadingId = null
                    if (path != null) {
                        downloadProgress = 1f
                        statusMessage = "${spec.label} (built-in) ready"
                        version++
                    } else {
                        statusMessage = "Could not prepare built-in model"
                    }
                    onReady(path)
                }
            }

            override fun download(spec: CoachModelSpec, onComplete: (String?) -> Unit) {
                if (downloadingId != null) return
                downloadingId = spec.id
                downloadProgress = 0f
                statusMessage = "Checking local model…"
                activeJob = scope.launch {
                    val existing = withContext(Dispatchers.IO) { modelPathIfDownloaded(spec) }
                    if (existing != null) {
                        downloadingId = null
                        downloadProgress = 1f
                        statusMessage = "${spec.label} ready"
                        onComplete(existing)
                        return@launch
                    }
                    val resumingFrom = withContext(Dispatchers.IO) {
                        val tmpFile = File(modelsDir, "${spec.fileName}.tmp")
                        if (tmpFile.exists()) tmpFile.length() else 0L
                    }
                    statusMessage = if (resumingFrom > 0L) {
                        "Resuming ${spec.label} (${resumingFrom / (1024 * 1024)} MB saved)…"
                    } else {
                        "Downloading ${spec.label} (${spec.sizeLabel})…"
                    }
                    var failureReason: String? = null
                    val resultPath = withContext(Dispatchers.IO) {
                        val target = File(modelsDir, spec.fileName)
                        val tmp = File(modelsDir, "${spec.fileName}.tmp")
                        runCatching {
                            var resumeOffset = if (tmp.exists()) tmp.length() else 0L
                            var currentUrl = validateHttpsModelUrl(spec.huggingFaceUrl)
                            var conn: HttpURLConnection
                            var redirects = 0
                            while (true) {
                                currentUrl = validateHttpsModelUrl(currentUrl)
                                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                                    instanceFollowRedirects = false
                                    connectTimeout = 15_000
                                    readTimeout = 30_000
                                    setRequestProperty("User-Agent", "TaMoFitness/1.0")
                                    if (resumeOffset > 0L) {
                                        setRequestProperty("Range", "bytes=$resumeOffset-")
                                    }
                                }
                                val code = conn.responseCode
                                if (code in 300..399 && redirects < 6) {
                                    val loc = conn.getHeaderField("Location") ?: error("Redirect missing Location")
                                    conn.disconnect()
                                    val resolved = URL(URL(currentUrl), loc.trim()).toString()
                                    currentUrl = validateHttpsModelUrl(resolved)
                                    redirects++
                                } else {
                                    break
                                }
                            }
                            val code = conn.responseCode
                            if (code == 416) {
                                conn.disconnect()
                                tmp.delete()
                                error("Partial file out of range — tap Download to retry")
                            }
                            if (code !in 200..299) {
                                conn.disconnect()
                                error("HTTP $code")
                            }
                            val isPartial = code == 206
                            if (!isPartial) {
                                resumeOffset = 0L
                            }
                            val contentLen = conn.contentLengthLong
                            val total = if (contentLen > 0L) resumeOffset + contentLen else spec.expectedBytes
                            var downloaded = resumeOffset
                            if (total > 0L && downloaded > 0L) {
                                withContext(Dispatchers.Main) {
                                    downloadProgress = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                }
                            }
                            conn.inputStream.use { input ->
                                FileOutputStream(tmp, isPartial).use { out ->
                                    val buf = ByteArray(64 * 1024)
                                    while (true) {
                                        coroutineContext.ensureActive()
                                        val read = input.read(buf)
                                        if (read < 0) break
                                        out.write(buf, 0, read)
                                        downloaded += read
                                        if (total > 0L) {
                                            val pct = (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                                            withContext(Dispatchers.Main) {
                                                downloadProgress = pct
                                            }
                                        }
                                    }
                                }
                            }
                            conn.disconnect()
                            if (!verifyGgufIntegrity(tmp, spec.expectedBytes, spec.expectedSha256)) {
                                tmp.delete()
                                error("Integrity check failed (corrupted or incomplete GGUF)")
                            }
                            if (target.exists()) target.delete()
                            if (!tmp.renameTo(target)) {
                                tmp.copyTo(target, overwrite = true)
                                tmp.delete()
                            }
                            target.absolutePath
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            failureReason = err.message ?: "Network error"
                        }.getOrNull()
                    }
                    downloadingId = null
                    if (resultPath != null) {
                        downloadProgress = 1f
                        statusMessage = "${spec.label} verified & ready"
                        version++
                    } else {
                        downloadProgress = 0f
                        statusMessage = if (failureReason != null) {
                            "Download failed: $failureReason (tap Download to retry)"
                        } else {
                            "Download paused — tap Download to resume"
                        }
                    }
                    onComplete(resultPath)
                }
            }

            override fun cancelDownload() {
                activeJob?.cancel()
                activeJob = null
                downloadingId = null
                downloadProgress = 0f
                statusMessage = "Download cancelled"
            }

            override fun deleteModel(spec: CoachModelSpec) {
                File(modelsDir, spec.fileName).delete()
                File(modelsDir, "${spec.fileName}.tmp").delete()
                statusMessage = "${spec.label} removed"
                version++
            }
        }
    }
}
