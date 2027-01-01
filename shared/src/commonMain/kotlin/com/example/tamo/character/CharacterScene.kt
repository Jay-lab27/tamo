package com.example.tamo.character

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.tamo.ui.LocalReducedMotion
import kotlinx.coroutines.delay

val LocalCharacterCelebrating = staticCompositionLocalOf { false }

/** The personal avatar uses the original layered 2D artwork everywhere.
 * Exercise demonstrations have their own independent 3D renderer. */
@Composable
fun CharacterScene(
    appearance: CharacterAppearance,
    modifier: Modifier = Modifier,
    motion: CharacterMotion = CharacterMotion.Idle,
    interactive: Boolean = false,
    animate: Boolean = true,
    lookX: Float = 0f,
    lookY: Float = 1f,
    onInteractiveEmote: ((CharacterMotion) -> Unit)? = null,
) {
    val visibility = rememberRenderVisibility()
    val reduced = LocalReducedMotion.current || !animate
    val haptic = LocalHapticFeedback.current
    var emoteIndex by remember { mutableIntStateOf(-1) }
    var emoteNonce by remember { mutableIntStateOf(0) }
    var activeEmote by remember { mutableStateOf<CharacterMotion?>(null) }

    LaunchedEffect(emoteNonce) {
        if (emoteNonce > 0) {
            delay(3000L)
            activeEmote = null
        }
    }

    val effectiveMotion = activeEmote ?: motion
    val tapModifier = if (interactive && !reduced) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClickLabel = "Animate companion"
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val nextIdx = (emoteIndex + 1) % InteractiveEmoteSequence.size
            emoteIndex = nextIdx
            val next = InteractiveEmoteSequence[nextIdx]
            if (onInteractiveEmote != null) {
                onInteractiveEmote(next)
            } else {
                activeEmote = next
                emoteNonce++
            }
        }
    } else Modifier

    AnimatedPixelCharacter(appearance, effectiveMotion, visibility.active, reduced,
        modifier.then(tapModifier).then(visibility.modifier).semantics(mergeDescendants = true) {
            contentDescription = "${appearance.type.label} animated 2D character, ${appearance.hair.label}, " +
                "${appearance.top.labelFor(appearance.type)}, ${appearance.bottom.labelFor(appearance.type)}, ${effectiveMotion.name}"
        },
        lookX = lookX,
        lookY = lookY)
}

// Kept for offline authoring/legacy code; the avatar UI does not call this renderer.
@Composable
internal expect fun CharacterDepthViewport(mesh: CharacterMesh, pose: FloatArray, yaw: Float,
    active: Boolean, modifier: Modifier, onReady: () -> Unit, onFailure: () -> Unit,
    onFrameBudget: (Int) -> Unit, previous: CharacterMesh? = null, blend: Float = 1f)
