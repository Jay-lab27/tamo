package com.example.tamo.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

@Composable
internal actual fun rememberDataTransferController(): DataTransferController {
    val context = LocalContext.current.applicationContext
    var pendingExportContent by remember { mutableStateOf<String?>(null) }
    var pendingExportCallback by remember { mutableStateOf<((Boolean, String) -> Unit)?>(null) }
    var pendingImportCallback by remember { mutableStateOf<((String?) -> Unit)?>(null) }
    var activeMimeType by remember { mutableStateOf("text/plain") }

    val createLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(activeMimeType)
    ) { uri ->
        val content = pendingExportContent
        val callback = pendingExportCallback
        pendingExportContent = null
        pendingExportCallback = null
        if (uri == null || content == null) {
            callback?.invoke(false, "Export cancelled")
            return@rememberLauncherForActivityResult
        }
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                it.write(content)
            } ?: error("Could not open destination file")
        }.onSuccess {
            callback?.invoke(true, "Saved to device")
        }.onFailure { err ->
            callback?.invoke(false, err.message ?: "Could not write file")
        }
    }

    val openLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val callback = pendingImportCallback
        pendingImportCallback = null
        if (uri == null) {
            callback?.invoke(null)
            return@rememberLauncherForActivityResult
        }
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        }.getOrNull()
        callback?.invoke(text)
    }

    return remember {
        object : DataTransferController {
            override val supported: Boolean = true
            override fun exportTextFile(
                fileName: String,
                mimeType: String,
                content: String,
                onResult: (Boolean, String) -> Unit
            ) {
                activeMimeType = mimeType
                pendingExportContent = content
                pendingExportCallback = onResult
                createLauncher.launch(fileName)
            }

            override fun importTextFile(mimeType: String, onResult: (String?) -> Unit) {
                pendingImportCallback = onResult
                openLauncher.launch(arrayOf(mimeType, "text/*", "*/*"))
            }
        }
    }
}
