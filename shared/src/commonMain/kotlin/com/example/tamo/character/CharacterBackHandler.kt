package com.example.tamo.character

import androidx.compose.runtime.Composable

@Composable
internal expect fun CharacterBackHandler(enabled: Boolean, onBack: () -> Unit)
