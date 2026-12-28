package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf

@Stable
interface CoachModelManager {
    val supported: Boolean
    val downloadingId: String?
    val downloadProgress: Float
    val statusMessage: String
    fun modelPathIfDownloaded(spec: CoachModelSpec): String?
    fun hasBundledModel(spec: CoachModelSpec): Boolean = false
    fun prepareBundledModel(spec: CoachModelSpec, onReady: (String?) -> Unit = {}) = onReady(null)
    fun download(spec: CoachModelSpec, onComplete: (String?) -> Unit = {})
    fun cancelDownload()
    fun deleteModel(spec: CoachModelSpec)
}

object NoOpCoachModelManager : CoachModelManager {
    override val supported: Boolean = false
    override val downloadingId: String? = null
    override val downloadProgress: Float = 0f
    override val statusMessage: String = "Model downloads are not available on this platform"
    override fun modelPathIfDownloaded(spec: CoachModelSpec): String? = null
    override fun download(spec: CoachModelSpec, onComplete: (String?) -> Unit) = onComplete(null)
    override fun cancelDownload() = Unit
    override fun deleteModel(spec: CoachModelSpec) = Unit
}

val LocalCoachModelManager = compositionLocalOf<CoachModelManager> { NoOpCoachModelManager }
val LocalGgufBridgeProvider = compositionLocalOf<LocalGgufBridge> { UnboundGgufBridge }

internal fun validateHttpsModelUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    require(trimmed.isNotEmpty() && !trimmed.any { it == '\r' || it == '\n' }) {
        "Invalid download URL."
    }
    require(trimmed.startsWith("https://", ignoreCase = true)) {
        "Model downloads require HTTPS."
    }
    val remainder = trimmed.substring(8)
    val authority = remainder.substringBefore('/').substringBefore('?').substringBefore('#')
    require(authority.isNotBlank() && '@' !in authority && !authority.startsWith('.')) {
        "Invalid model download host."
    }
    return "https://$remainder"
}

@Composable
internal expect fun rememberCoachModelManager(): CoachModelManager
