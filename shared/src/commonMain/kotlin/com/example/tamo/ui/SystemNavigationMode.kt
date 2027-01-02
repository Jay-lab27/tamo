package com.example.tamo.ui

import androidx.compose.runtime.Composable

internal enum class SystemNavigationMode { Gesture, Buttons, Unknown }

@Composable
internal expect fun rememberSystemNavigationMode(): SystemNavigationMode
