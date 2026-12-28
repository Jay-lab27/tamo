package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
internal actual fun rememberCoachModelManager(): CoachModelManager = remember { NoOpCoachModelManager }
