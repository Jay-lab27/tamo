package com.example.tamo.character

import androidx.compose.runtime.Composable

// This studio is the root view on iOS; its visible Back button handles the flow.
@Composable
internal actual fun CharacterBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
