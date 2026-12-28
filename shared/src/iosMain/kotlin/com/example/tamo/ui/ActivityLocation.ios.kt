package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal actual fun rememberLocationTracker(allowOnlineMapTiles: Boolean): LocationTracker = remember { NoOpLocationTracker }
