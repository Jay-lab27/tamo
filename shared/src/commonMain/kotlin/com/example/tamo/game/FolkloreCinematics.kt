package com.example.tamo.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.LocalTamoType
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun cinematicProgress(key: Any, reducedMotion: Boolean, duration: Int): Float {
    val progress = remember(key) { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(progress, reducedMotion) {
        if (reducedMotion) progress.snapTo(1f)
        else progress.animateTo(1f, tween(duration, easing = FastOutSlowInEasing))
    }
    return progress.value
}

/** A short, non-interactive title reveal over the existing game view. */
@Composable
internal fun BossEntranceCinematic(boss: EnemyType, portrait: ImageBitmap, reducedMotion: Boolean) {
    val p = cinematicProgress(boss, reducedMotion, 1050)
    val alpha = if (reducedMotion) 1f else (p * 7f).coerceIn(0f, 1f) * ((1f - p) * 6f).coerceIn(0f, 1f)
    val red = Color(0xFFD72939)
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }) {
        Canvas(Modifier.fillMaxSize()) {
            val band = size.height * 0.28f
            drawRect(Color.Black.copy(alpha = 0.28f))
            drawRect(
                Brush.horizontalGradient(listOf(Color(0xFF17090D), Color(0xFF49121B), Color(0xFF10090B))),
                topLeft = Offset(0f, (size.height - band) / 2),
                size = androidx.compose.ui.geometry.Size(size.width, band)
            )
            val top = (size.height - band) / 2
            drawLine(red, Offset(0f, top), Offset(size.width, top), 2.dp.toPx())
            drawLine(red, Offset(0f, top + band), Offset(size.width, top + band), 2.dp.toPx())
            if (!reducedMotion) {
                repeat(14) { i ->
                    val x = ((i * 0.173f + p * 0.45f) % 1f) * size.width
                    val y = top + ((i * 0.137f) % 1f) * band
                    drawLine(red.copy(alpha = 0.22f), Offset(x, y), Offset(x + 22.dp.toPx(), y - 5.dp.toPx()), 1.dp.toPx())
                }
            }
        }
        Row(
            Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 20.dp)
                .graphicsLayer { translationX = if (reducedMotion) 0f else (1f - p) * 35f },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PixelSprite(portrait, 92.dp, Modifier.graphicsLayer {
                val scale = if (reducedMotion) 1f else 0.82f + 0.18f * p
                scaleX = scale; scaleY = scale
            })
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("MAJOR BOSS  /  INCOMING", fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = Color(0xFFFF9D9D), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(boss.title.uppercase(), fontFamily = LocalTamoType.current.heading, fontSize = 27.sp, color = Color.White, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(boss.habitat, fontFamily = LocalTamoType.current.mono, fontSize = 10.sp, color = Color(0xFFE6BBC0), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun DefeatCinematicBackdrop(reducedMotion: Boolean, accent: Color) {
    val p = cinematicProgress("defeat", reducedMotion, 1600)
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(size.width * 0.5f, size.height * 0.23f)
        drawRect(Brush.radialGradient(listOf(accent.copy(alpha = 0.34f * p), Color.Transparent), center, size.maxDimension * 0.72f))
        repeat(36) { i ->
            val angle = i * 2.39996f
            val distance = (0.08f + (i % 9) * 0.045f) * size.minDimension * p
            val point = Offset(center.x + cos(angle) * distance, center.y + sin(angle) * distance)
            drawCircle(accent.copy(alpha = (0.45f * (1f - p) + 0.08f).coerceAtMost(1f)), (1 + i % 3).dp.toPx(), point)
        }
        val inset = 10.dp.toPx()
        drawLine(accent.copy(alpha = 0.55f), Offset(inset, inset), Offset(size.width - inset, inset), 1.dp.toPx())
        drawLine(accent.copy(alpha = 0.55f), Offset(inset, size.height - inset), Offset(size.width - inset, size.height - inset), 1.dp.toPx())
    }
}
