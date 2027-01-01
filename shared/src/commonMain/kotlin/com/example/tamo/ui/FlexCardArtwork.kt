package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.tamo.character.CharacterType
import kotlin.math.roundToInt

private val ShareMonthNames = listOf(
    "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
    "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"
)

internal fun formatShareDateUpper(timestampMs: Long): String {
    val iso = if (timestampMs > 0L) localDay(timestampMs) else localDay()
    if (!validDay(iso)) return iso.uppercase()
    val year = iso.substring(0, 4)
    val monthIdx = (iso.substring(5, 7).toIntOrNull() ?: 1).coerceIn(1, 12) - 1
    val day = iso.substring(8, 10).toIntOrNull() ?: 1
    return "${ShareMonthNames[monthIdx]} $day, $year"
}

@Composable
internal fun FlexCardArtwork(
    s: PrototypeState,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    liveCameraOverlay: Boolean = false,
    showOverlayContent: Boolean = true
) {
    val content = s.shareContent()
    val dims = shareDimensions(s.shareRatio)
    val tamoType = LocalTamoType.current
    val image = s.sharePhoto
    val hasPhoto = image != null
    val isFullBleedPhoto = s.shareTemplate == "Photo" && hasPhoto
    val isEditorial = s.shareTemplate == "Editorial"
    val isMinimal = s.shareTemplate == "Minimal"
    val isObsidian = s.shareTemplate == "Black + red"
    val isHero = s.shareTemplate == "Character"
    val isClear = s.shareTemplate == "Transparent"
    val usesCameraBackdrop = isFullBleedPhoto || liveCameraOverlay

    val lightStudioCard = !usesCameraBackdrop && !isClear && (
        (isMinimal && s.shareWhite) ||
            (isEditorial && !s.shareWhite) ||
            (!isMinimal && !isEditorial && !s.shareWhite)
    )
    val cardDark = !lightStudioCard
    val accentPalette = s.effectiveShareAccent(dark = cardDark)
    val accentFill = if (lightStudioCard) accentPalette.fillLight else accentPalette.fillDark
    val onAccentFill = if (lightStudioCard) accentPalette.onFillLight else accentPalette.onFillDark
    val accentInk = if (lightStudioCard) accentPalette.lightInk else accentPalette.darkInk

    val foreground = when {
        usesCameraBackdrop -> if (s.shareWhite) Color.White else Color(0xFF14161B)
        isClear -> if (s.shareWhite) Color.White else Color(0xFF14161B)
        lightStudioCard -> Color(0xFF13151A)
        else -> Color.White
    }

    val background = when {
        liveCameraOverlay -> Color.Transparent
        isFullBleedPhoto -> Color(0xFF0A0B0E)
        isClear -> Color.Transparent
        isMinimal -> if (s.shareWhite) Color(0xFFF6F4EE) else Color(0xFF0B0C10)
        isEditorial -> if (s.shareWhite) Color(0xFF0A0B0E) else Color(0xFFEDE9DE)
        lightStudioCard -> Color(0xFFF1F2F6)
        else -> when (s.shareCardSurface) {
            "Carbon" -> Color(0xFF0D0E13)
            "Editorial" -> Color(0xFF101014)
            else -> Color(0xFF090A0E)
        }
    }

    val titleFontFamily = FlexTitleFont.fromId(s.shareFont).resolveFamily(tamoType)
    val wUnit = normalizeWeightUnit(s.weightUnit)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(dims.first.toFloat() / dims.second)
            .background(background)
            .semantics {
                contentDescription = "Flex card: ${content.title}. " + content.metrics.joinToString { "${it.label} ${it.value} ${it.unit}" }
            }
    ) {
        val scale = (maxWidth.value / 290f).coerceIn(0.76f, 1.85f)
        val isSquare = s.shareRatio == "Square"
        val isPortrait = s.shareRatio == "Portrait"
        val compactMul = if (isSquare) 0.86f else if (isPortrait) 0.94f else 1f
        val colorFilter = shareColorFilter(s.shareFilter)

        // Full-bleed Photo mode
        if (isFullBleedPhoto && image.width > 0 && image.height > 0 && maxWidth > 0.dp && maxHeight > 0.dp) {
            val photoRatio = image.width.toFloat() / image.height
            val frameRatio = maxWidth / maxHeight
            val baseWidth = if (photoRatio > frameRatio) maxHeight * photoRatio else maxWidth
            val baseHeight = baseWidth / photoRatio
            val density = LocalDensity.current
            val frameWidth = with(density) { maxWidth.toPx() }
            val frameHeight = with(density) { maxHeight.toPx() }
            val limits = sharePhotoPanLimits(photoRatio, frameRatio, s.sharePhotoZoom)
            Box(Modifier.matchParentSize().clipToBounds()) {
                Image(
                    image,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .requiredSize(baseWidth, baseHeight)
                        .align(Alignment.Center)
                        .graphicsLayer {
                            scaleX = if (s.sharePhotoFlipped) -s.sharePhotoZoom else s.sharePhotoZoom
                            scaleY = s.sharePhotoZoom
                            translationX = s.sharePhotoX.coerceIn(-limits.first, limits.first) * frameWidth
                            translationY = s.sharePhotoY.coerceIn(-limits.second, limits.second) * frameHeight
                        }
                )
                if (interactive) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .pointerInput(image, s.shareRatio) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val nextZoom = (s.sharePhotoZoom * zoom).coerceIn(1f, 3f)
                                    val activeLimits = sharePhotoPanLimits(photoRatio, frameRatio, nextZoom)
                                    s.sharePhotoZoom = nextZoom
                                    s.sharePhotoX = if (activeLimits.first == 0f) 0f else (s.sharePhotoX + pan.x / frameWidth).coerceIn(-activeLimits.first, activeLimits.first)
                                    s.sharePhotoY = if (activeLimits.second == 0f) 0f else (s.sharePhotoY + pan.y / frameHeight).coerceIn(-activeLimits.second, activeLimits.second)
                                }
                            }
                    )
                }
            }
            if (s.shareWhite) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.08f * (s.shareScrim / 0.25f).coerceIn(0f, 1.8f)),
                                0.55f to Color.Black.copy(alpha = 0.14f * (s.shareScrim / 0.25f).coerceIn(0f, 2f)),
                                1f to Color.Black.copy(alpha = (s.shareScrim * 1.45f).coerceIn(0f, 0.88f))
                            )
                        )
                )
            }
        }

        // Subtle signature Nothing-OS micro-dot matrix + restrained corner accent ambiance on studio graphic cards
        if (!usesCameraBackdrop && !isClear && s.shareTemplateEnabled && !isMinimal) {
            Canvas(Modifier.matchParentSize()) {
                val dotStep = (14 * scale).dp.toPx().coerceAtLeast(10f)
                val dotRadius = (0.85 * scale).dp.toPx().coerceAtLeast(0.7f)
                val dotColor = foreground.copy(alpha = if (cardDark) 0.055f else 0.050f)
                var y = dotStep * 0.6f
                while (y < size.height) {
                    var x = dotStep * 0.6f
                    while (x < size.width) {
                        drawCircle(dotColor, dotRadius, Offset(x, y))
                        x += dotStep
                    }
                    y += dotStep
                }
            }
            if (isObsidian || isHero) {
                Box(
                    Modifier
                        .matchParentSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    accentFill.copy(alpha = if (cardDark) 0.14f else 0.08f),
                                    Color.Transparent
                                ),
                                center = Offset(Float.POSITIVE_INFINITY, 0f),
                                radius = 640f
                            )
                        )
                )
            }
        }

        // Precision Hardware / Film corner reticle overlay on graphic cards
        if (!usesCameraBackdrop && !isClear && s.shareTemplateEnabled && s.shareFrame in setOf("Hardware", "Film")) {
            Canvas(Modifier.matchParentSize().padding((10 * scale).dp)) {
                val tick = (11 * scale).dp.toPx()
                val stroke = (1.1 * scale).dp.toPx()
                val tickColor = if (s.shareFrame == "Hardware") accentInk.copy(alpha = 0.45f) else foreground.copy(alpha = 0.24f)
                // TL
                drawLine(tickColor, Offset.Zero, Offset(tick, 0f), stroke)
                drawLine(tickColor, Offset.Zero, Offset(0f, tick), stroke)
                // TR
                drawLine(tickColor, Offset(size.width - tick, 0f), Offset(size.width, 0f), stroke)
                drawLine(tickColor, Offset(size.width, 0f), Offset(size.width, tick), stroke)
                // BL
                drawLine(tickColor, Offset(0f, size.height - tick), Offset(0f, size.height), stroke)
                drawLine(tickColor, Offset(0f, size.height), Offset(tick, size.height), stroke)
                // BR
                drawLine(tickColor, Offset(size.width - tick, size.height), Offset(size.width, size.height), stroke)
                drawLine(tickColor, Offset(size.width, size.height - tick), Offset(size.width, size.height), stroke)
            }
        }

        val visibleMetrics = content.metrics.filter { it.label !in s.shareHiddenMetrics }
        val route = if (s.shareRouteVisible) {
            s.shareRoute?.privateSegments(s.hideRouteEnds).orEmpty()
        } else emptyList()

        val workoutOverlay = remember(s.shareSource, s.shareSessionId, s.savedWorkouts.size, s.weightUnit) {
            if (s.shareSource in setOf("Workout", "Body Map")) {
                val w = if (s.shareSessionId.isBlank()) s.savedWorkouts.firstOrNull() else s.savedWorkouts.find { it.id == s.shareSessionId }
                w?.let { it to s.computeWorkoutJournalSummary(it) }
            } else null
        }
        val activityEntry = remember(s.shareSource, s.shareSessionId, s.savedActivities.size) {
            if (s.shareSource == "Outdoor activity") {
                if (s.shareSessionId.isBlank()) s.savedActivities.firstOrNull() else s.savedActivities.find { it.id == s.shareSessionId }
            } else null
        }
        val rankSnapshot = remember(s.shareSource, s.shareShowRankBadge, s.savedWorkouts.size, s.savedActivities.size, s.unlockedAchievements.size, s.level) {
            if (s.shareSource == "Rank" || s.shareShowRankBadge) s.computeTamoRank() else null
        }

        val rawHeadline = s.shareCustomHeadline.trim().ifBlank {
            workoutOverlay?.first?.title ?: content.title
        }
        val timestampMs = workoutOverlay?.first?.timestamp ?: activityEntry?.timestamp ?: 0L
        val formattedDate = remember(timestampMs) { formatShareDateUpper(timestampMs) }
        val dayNumber = (s.savedWorkouts.size + s.savedActivities.size).coerceAtLeast(1)
        val hasBreakdownRows = s.shareShowBreakdown && (workoutOverlay?.second?.exerciseLines?.isNotEmpty() == true)
        val effectiveMetrics = if (hasBreakdownRows) {
            visibleMetrics.filterNot { it.label == "Top lift" }
        } else visibleMetrics

        val profileFemale = s.exerciseAthlete == ExerciseAthleteVariant.Female || s.appearance.type == CharacterType.Female
        val anatomyBuild = s.effectiveShareAnatomyBuild()
        val femaleBodyMap = anatomyBuild.resolveFemale(profileFemale)
        val anatomyFinish = s.effectiveShareAnatomyFinish()
        val anatomyScaleMul = FlexAnatomyScale.fromId(s.shareAnatomyScale).mul
        val anatomyFibers = s.shareAnatomyFibers
        val journalSummary = workoutOverlay?.second
        val bodyRegionsPrimary: Set<FlexMuscleRegion>
        val bodyRegionsSecondary: Set<FlexMuscleRegion>
        if (s.shareAnatomyCustomMuscles && (s.shareCustomPrimaryMuscles.isNotEmpty() || s.shareCustomSecondaryMuscles.isNotEmpty())) {
            bodyRegionsPrimary = s.shareCustomPrimaryMuscles.toSet()
            bodyRegionsSecondary = s.shareCustomSecondaryMuscles.toSet() - bodyRegionsPrimary
        } else if (journalSummary != null) {
            bodyRegionsPrimary = journalSummary.primaryRegions
            bodyRegionsSecondary = journalSummary.secondaryRegions
        } else {
            val heat = s.computeMuscleHeatMap(FlexPeriodWindow.D30).filter { it.effectiveSets > 0.5 }
            bodyRegionsPrimary = heat.sortedByDescending { it.effectiveSets }.take(2).map { it.region }.toSet()
            bodyRegionsSecondary = heat.sortedByDescending { it.effectiveSets }.drop(2).take(3).map { it.region }.toSet()
        }
        val preferBack = bodyRegionsPrimary.any {
            it in setOf(FlexMuscleRegion.Back, FlexMuscleRegion.Glutes, FlexMuscleRegion.Hamstrings)
        } && FlexMuscleRegion.Chest !in bodyRegionsPrimary
        val hasAnyMuscles = bodyRegionsPrimary.isNotEmpty() || bodyRegionsSecondary.isNotEmpty()
        val showBodyMapVisual = when (s.shareBodyMapSide) {
            "Off" -> false
            "Front", "Back", "Dual" -> s.shareAnatomyCustomMuscles ||
                (s.shareSource in setOf("Workout", "Body Map", "Exercise PR") && hasAnyMuscles)
            else -> s.shareAnatomyCustomMuscles ||
                (s.shareSource == "Body Map" || (s.shareSource == "Workout" && bodyRegionsPrimary.isNotEmpty()))
        }

        if (s.shareTemplateEnabled && showOverlayContent) {
            val isStickerLayout = s.shareLayout == "Strava" || s.shareLayout == "Sticker"
            val isGridLayout = s.shareLayout == "Grid"
            val isSideLayout = s.shareLayout == "Side"
            val textShadow = when {
                isClear && s.shareWhite -> Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 1.5f), 8f)
                isClear && !s.shareWhite -> Shadow(Color.White.copy(alpha = 0.45f), Offset(0f, 1f), 4f)
                isFullBleedPhoto && s.shareWhite -> Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 10f)
                liveCameraOverlay && s.shareWhite -> Shadow(Color.Black.copy(alpha = 0.72f), Offset(0f, 2f), 10f)
                else -> Shadow.None
            }
            val glassBg = if (s.shareWhite) Color(0xFF101116).copy(alpha = 0.74f) else Color.White.copy(alpha = 0.88f)
            val glassBorder = if (s.shareWhite) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
            val pad = ((if (isSquare) 16f else 22f) * scale).dp
            val heroSize = (if (visibleMetrics.size <= 2) 40f else 33f) * scale * compactMul
            val subSize = (15.5f * scale * compactMul).coerceAtLeast(11.5f)
            val titleSize = (if (titleFontFamily == tamoType.dots) 19f else 22.5f) * scale * compactMul

            @Composable
            fun IdentityHeaderBar(compact: Boolean = false) {
                if (!s.shareShowIdentity && !s.shareShowDayCount && !s.shareShowRankBadge) return
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (s.shareShowIdentity) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
                        ) {
                            Box(
                                Modifier
                                    .size((18 * scale).dp)
                                    .clip(RoundedCornerShape((5 * scale).dp))
                                    .background(accentFill.copy(alpha = 0.18f))
                                    .border(0.75.dp, accentFill.copy(alpha = 0.45f), RoundedCornerShape((5 * scale).dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    s.name.trim().take(1).uppercase().ifBlank { "T" },
                                    fontFamily = tamoType.mono,
                                    fontSize = (9.5f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = foreground
                                )
                            }
                            Text(
                                s.name.ifBlank { "Athlete" },
                                fontFamily = tamoType.body,
                                fontSize = (if (compact) 10.5f else 11.5f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(shadow = textShadow)
                            )
                        }
                    } else Spacer(Modifier.width(1.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy((5 * scale).dp), verticalAlignment = Alignment.CenterVertically) {
                        if (s.shareShowDayCount) {
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(foreground.copy(alpha = 0.10f))
                                    .padding(horizontal = (7 * scale).dp, vertical = (2 * scale).dp)
                            ) {
                                Text("DAY $dayNumber", fontFamily = tamoType.mono, fontSize = (8.5f * scale).sp, fontWeight = FontWeight.Bold, color = accentInk)
                            }
                        }
                        if (s.shareShowRankBadge && rankSnapshot != null) {
                            Row(
                                Modifier
                                    .clip(CircleShape)
                                    .background(rankSnapshot.tier.accentColor.copy(alpha = 0.16f))
                                    .border(0.75.dp, rankSnapshot.tier.accentColor.copy(alpha = 0.55f), CircleShape)
                                    .padding(horizontal = (7 * scale).dp, vertical = (2 * scale).dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((4 * scale).dp)
                            ) {
                                Box(Modifier.size((5 * scale).dp).clip(CircleShape).background(rankSnapshot.tier.accentColor))
                                Text(rankSnapshot.displayTitle.uppercase(), fontFamily = tamoType.mono, fontSize = (8f * scale).sp, fontWeight = FontWeight.Bold, color = foreground)
                            }
                        }
                    }
                }
            }

            @Composable
            fun FooterBrand(center: Boolean) {
                val showFooter = s.shareBrand || (s.shareXp && content.hasData && content.xp > 0)
                if (!showFooter) return
                Column(
                    horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy((3 * scale).dp)
                ) {
                    if (s.shareXp && content.hasData && content.xp > 0) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(accentFill)
                                .padding(horizontal = (9 * scale).dp, vertical = (2.5f * scale).dp)
                        ) {
                            Text("+${content.xp} XP", fontFamily = tamoType.mono, fontSize = (8.5f * scale).coerceAtLeast(8f).sp, color = onAccentFill, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (s.shareBrand) {
                        Text(
                            "TAMO.",
                            fontFamily = tamoType.dots,
                            fontSize = (13.5f * scale * compactMul).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (1.8f * scale).sp,
                            style = TextStyle(shadow = textShadow),
                            color = foreground
                        )
                        Text(
                            "TRAIN · GROW · REPEAT",
                            fontFamily = tamoType.mono,
                            fontSize = (7 * scale).coerceAtLeast(6.5f).sp,
                            letterSpacing = (1.2f * scale).sp,
                            style = TextStyle(shadow = textShadow),
                            color = foreground.copy(alpha = 0.68f)
                        )
                    }
                }
            }

            @Composable
            fun BuiltStickerCluster() {
                val stickerScrimAlpha = if (isClear || usesCameraBackdrop) s.shareScrim.coerceIn(0f, 0.85f) else 0f
                val showCustomHeadlineInSticker = s.shareCustomHeadline.isNotBlank()
                val stickerContainerMod = Modifier
                    .fillMaxWidth()
                    .let { mod ->
                        if (stickerScrimAlpha >= 0.08f) {
                            val pillColor = if (s.shareWhite) Color(0xFF0E1015).copy(alpha = stickerScrimAlpha) else Color.White.copy(alpha = (stickerScrimAlpha + 0.14f).coerceAtMost(0.92f))
                            val pillBorder = if (s.shareWhite) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)
                            val radius = (when (s.shareFrame) { "Editorial" -> 12f; "Minimal" -> 22f; else -> 16f } * scale).dp
                            mod
                                .clip(RoundedCornerShape(radius))
                                .background(pillColor)
                                .border(0.75.dp, pillBorder, RoundedCornerShape(radius))
                                .padding(horizontal = (14 * scale).dp, vertical = (14 * scale).dp)
                        } else mod
                    }

                // Customizable Built-style vertical sticker: honors identity, headline, date, metrics, breakdown & Front/Back anatomy
                Column(
                    stickerContainerMod,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((6 * scale * compactMul).dp)
                ) {
                    if (s.shareShowIdentity || s.shareShowRankBadge) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((6 * scale).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (s.shareShowIdentity) {
                                Text(
                                    s.name.ifBlank { "Athlete" },
                                    fontFamily = tamoType.body,
                                    fontSize = (10.5f * scale).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = foreground.copy(alpha = 0.88f),
                                    style = TextStyle(shadow = textShadow)
                                )
                            }
                            if (s.shareShowRankBadge && rankSnapshot != null) {
                                Box(
                                    Modifier
                                        .clip(CircleShape)
                                        .background(rankSnapshot.tier.accentColor.copy(alpha = 0.22f))
                                        .border(0.75.dp, rankSnapshot.tier.accentColor.copy(alpha = 0.55f), CircleShape)
                                        .padding(horizontal = (7 * scale).dp, vertical = (2 * scale).dp)
                                ) {
                                    Text(rankSnapshot.displayTitle.uppercase(), fontFamily = tamoType.mono, fontSize = (7.5f * scale).sp, fontWeight = FontWeight.Bold, color = foreground)
                                }
                            }
                        }
                    }
                    if (s.shareShowDate) {
                        Text(
                            formattedDate,
                            fontFamily = tamoType.mono,
                            fontSize = (8 * scale).coerceAtLeast(7.5f).sp,
                            letterSpacing = (1.1f * scale).sp,
                            color = foreground.copy(alpha = 0.65f),
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                    if (showCustomHeadlineInSticker) {
                        Text(
                            s.shareCustomHeadline.trim(),
                            fontFamily = titleFontFamily,
                            fontSize = (18f * scale * compactMul).sp,
                            fontWeight = FontWeight.Bold,
                            color = foreground,
                            textAlign = TextAlign.Center,
                            style = TextStyle(shadow = textShadow),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (s.shareShowDayCount) {
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(foreground.copy(alpha = 0.12f))
                                .border(0.75.dp, foreground.copy(alpha = 0.22f), CircleShape)
                                .padding(horizontal = (10 * scale).dp, vertical = (3 * scale).dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((5 * scale).dp)
                        ) {
                            Box(Modifier.size((5 * scale).dp).clip(CircleShape).background(accentFill))
                            val pillTag = when {
                                s.shareSource == "Rest Day" -> "REST DAY · DAY $dayNumber"
                                journalSummary != null -> "${journalSummary.split.badge} · DAY $dayNumber"
                                activityEntry != null -> "${activityEntry.type.uppercase()} · DAY $dayNumber"
                                else -> "DAY $dayNumber"
                            }
                            Text(
                                pillTag,
                                fontFamily = tamoType.mono,
                                fontSize = (9.5f * scale * compactMul).sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (1.2f * scale).sp,
                                color = foreground,
                                style = TextStyle(shadow = textShadow)
                            )
                        }
                    }
                    effectiveMetrics.take(if (isSquare) 3 else 4).forEach { m ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((0.5f * scale).dp)) {
                            Text(
                                m.label.uppercase(),
                                fontFamily = tamoType.mono,
                                fontSize = (7.5f * scale).coerceAtLeast(7f).sp,
                                letterSpacing = (1.3f * scale).sp,
                                color = foreground.copy(alpha = 0.72f),
                                style = TextStyle(shadow = textShadow)
                            )
                            Text(
                                if (m.unit.isBlank()) m.value else "${m.value} ${m.unit}",
                                fontFamily = titleFontFamily,
                                fontSize = (18.5f * scale * compactMul).sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.4f * scale).sp,
                                color = foreground,
                                style = TextStyle(shadow = textShadow, fontFeatureSettings = "tnum"),
                                maxLines = 1
                            )
                        }
                    }
                    val stickerLines = journalSummary?.exerciseLines.orEmpty().take(if (isSquare) 2 else 3)
                    if (s.shareShowBreakdown && stickerLines.isNotEmpty()) {
                        Column(
                            Modifier.fillMaxWidth(0.78f).padding(top = (2 * scale).dp),
                            verticalArrangement = Arrangement.spacedBy((2.5f * scale).dp)
                        ) {
                            stickerLines.forEach { ex ->
                                val rightVal = if (ex.volumeKg > 0.0) {
                                    "${formatVolume(ex.volumeKg, wUnit)} ${wUnit.uppercase()}"
                                } else "${ex.workingSets} sets"
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(ex.name, fontSize = (9.5f * scale).sp, color = foreground.copy(alpha = 0.85f), style = TextStyle(shadow = textShadow), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width((6 * scale).dp))
                                    Text(rightVal, fontFamily = tamoType.mono, fontSize = (8.5f * scale).sp, color = foreground.copy(alpha = 0.68f), style = TextStyle(shadow = textShadow))
                                }
                            }
                        }
                    }
                    if (showBodyMapVisual) {
                        val dualSticker = s.shareBodyMapSide == "Dual" || (s.shareBodyMapSide == "Auto" && (
                            (bodyRegionsPrimary + bodyRegionsSecondary).any { it in setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Quadriceps, FlexMuscleRegion.Abs, FlexMuscleRegion.Shoulders, FlexMuscleRegion.Arms) } &&
                                (bodyRegionsPrimary + bodyRegionsSecondary).any { it in setOf(FlexMuscleRegion.Back, FlexMuscleRegion.Glutes, FlexMuscleRegion.Hamstrings, FlexMuscleRegion.Calves) }
                            ))
                        val stickerDarkSurface = if (isClear || usesCameraBackdrop) s.shareWhite else !lightStudioCard
                        if (dualSticker) {
                            val figW = 50f * scale * compactMul * anatomyScaleMul
                            val figH = 112.5f * scale * compactMul * anatomyScaleMul
                            Row(
                                horizontalArrangement = Arrangement.spacedBy((12 * scale * compactMul).dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((2 * scale).dp)) {
                                    Text("FRONT", fontFamily = tamoType.mono, fontSize = (7 * scale).sp, color = foreground.copy(alpha = 0.62f), style = TextStyle(shadow = textShadow))
                                    AnatomicalStickerSilhouette(
                                        female = femaleBodyMap,
                                        primaryRegions = bodyRegionsPrimary,
                                        secondaryRegions = bodyRegionsSecondary,
                                        preferBack = false,
                                        darkSurface = stickerDarkSurface,
                                        accentOverride = accentFill,
                                        anatomyFinish = anatomyFinish,
                                        showStriations = anatomyFibers,
                                        buildOverride = anatomyBuild,
                                        modifier = Modifier.size(width = figW.dp, height = figH.dp)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((2 * scale).dp)) {
                                    Text("BACK", fontFamily = tamoType.mono, fontSize = (7 * scale).sp, color = foreground.copy(alpha = 0.62f), style = TextStyle(shadow = textShadow))
                                    AnatomicalStickerSilhouette(
                                        female = femaleBodyMap,
                                        primaryRegions = bodyRegionsPrimary,
                                        secondaryRegions = bodyRegionsSecondary,
                                        preferBack = true,
                                        darkSurface = stickerDarkSurface,
                                        accentOverride = accentFill,
                                        anatomyFinish = anatomyFinish,
                                        showStriations = anatomyFibers,
                                        buildOverride = anatomyBuild,
                                        modifier = Modifier.size(width = figW.dp, height = figH.dp)
                                    )
                                }
                            }
                        } else {
                            val figW = 60f * scale * compactMul * anatomyScaleMul
                            val figH = 135f * scale * compactMul * anatomyScaleMul
                            AnatomicalStickerSilhouette(
                                female = femaleBodyMap,
                                primaryRegions = bodyRegionsPrimary,
                                secondaryRegions = bodyRegionsSecondary,
                                preferBack = if (s.shareBodyMapSide == "Back") true else if (s.shareBodyMapSide == "Front") false else preferBack,
                                darkSurface = stickerDarkSurface,
                                accentOverride = accentFill,
                                anatomyFinish = anatomyFinish,
                                showStriations = anatomyFibers,
                                buildOverride = anatomyBuild,
                                modifier = Modifier.size(width = figW.dp, height = figH.dp)
                            )
                        }
                    } else if (route.isNotEmpty()) {
                        ShareRouteView(route, accentFill, foreground, Modifier.size((94 * scale * compactMul).dp))
                    } else if (s.shareSource == "Rank" && rankSnapshot != null) {
                        TamoRankEmblem(rankSnapshot.tier, rankSnapshot.division, size = (58 * scale * compactMul).dp)
                    }
                    if (s.shareCustomCaption.isNotBlank()) {
                        Text(
                            s.shareCustomCaption.trim(),
                            fontSize = (9.5f * scale).sp,
                            fontStyle = FontStyle.Italic,
                            color = foreground.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                }
            }

            // Viral Gym-Mirror Side-Rail Overlay (compact top-left column keeps athlete physique unobstructed!)
            @Composable
            fun MirrorRailCluster() {
                val railScrim = if (isClear || usesCameraBackdrop) s.shareScrim.coerceIn(0f, 0.85f) else 0f
                val railMod = Modifier
                    .widthIn(min = (92 * scale).dp, max = (132 * scale).dp)
                    .let { mod ->
                        if (railScrim >= 0.12f) {
                            val fill = if (s.shareWhite) Color(0xFF0A0B0F).copy(alpha = railScrim) else Color.White.copy(alpha = (railScrim + 0.14f).coerceAtMost(0.92f))
                            val stroke = if (s.shareWhite) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
                            mod
                                .clip(RoundedCornerShape((16 * scale).dp))
                                .background(fill)
                                .border(0.75.dp, stroke, RoundedCornerShape((16 * scale).dp))
                                .padding(horizontal = (10 * scale).dp, vertical = (11 * scale).dp)
                        } else mod
                    }
                Column(
                    railMod,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((7 * scale * compactMul).dp)
                ) {
                    if (s.shareShowDayCount) {
                        Text(
                            "DAY $dayNumber",
                            fontFamily = tamoType.heading,
                            fontSize = (12.5f * scale * compactMul).sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (0.9f * scale).sp,
                            color = foreground,
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                    val railHeadline = s.shareCustomHeadline.trim().ifBlank {
                        when {
                            s.shareSource == "Rest Day" -> "REST DAY"
                            journalSummary != null -> journalSummary.split.badge
                            else -> rawHeadline
                        }
                    }
                    if (railHeadline.isNotBlank()) {
                        Text(
                            railHeadline.uppercase(),
                            fontFamily = tamoType.mono,
                            fontSize = (8.5f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (1.1f * scale).sp,
                            color = accentInk,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                    effectiveMetrics.take(3).forEach { m ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                m.label,
                                fontFamily = tamoType.body,
                                fontSize = (7.8f * scale).coerceAtLeast(7f).sp,
                                color = foreground.copy(alpha = 0.74f),
                                style = TextStyle(shadow = textShadow)
                            )
                            Text(
                                if (m.unit.isBlank()) m.value else "${m.value} ${m.unit}",
                                fontFamily = titleFontFamily,
                                fontSize = (13.5f * scale * compactMul).sp,
                                fontWeight = FontWeight.Black,
                                color = foreground,
                                style = TextStyle(shadow = textShadow, fontFeatureSettings = "tnum"),
                                maxLines = 1
                            )
                        }
                    }
                    if (showBodyMapVisual) {
                        val stickerDarkSurface = if (isClear || usesCameraBackdrop) s.shareWhite else !lightStudioCard
                        val figW = 54f * scale * compactMul * anatomyScaleMul
                        val figH = 122f * scale * compactMul * anatomyScaleMul
                        AnatomicalStickerSilhouette(
                            female = femaleBodyMap,
                            primaryRegions = bodyRegionsPrimary,
                            secondaryRegions = bodyRegionsSecondary,
                            preferBack = if (s.shareBodyMapSide == "Back") true else if (s.shareBodyMapSide == "Front") false else preferBack,
                            darkSurface = stickerDarkSurface,
                            accentOverride = accentFill,
                            anatomyFinish = anatomyFinish,
                            showStriations = anatomyFibers,
                            buildOverride = anatomyBuild,
                            modifier = Modifier.size(width = figW.dp, height = figH.dp)
                        )
                    } else if (route.isNotEmpty()) {
                        ShareRouteView(route, accentFill, foreground, Modifier.size((74 * scale * compactMul).dp))
                    } else if (s.shareSource == "Rank" && rankSnapshot != null) {
                        TamoRankEmblem(rankSnapshot.tier, rankSnapshot.division, size = (48 * scale * compactMul).dp)
                    }
                    if (s.shareBrand) {
                        Text(
                            "TAMO.",
                            fontFamily = tamoType.dots,
                            fontSize = (10.5f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (1.6f * scale).sp,
                            color = foreground.copy(alpha = 0.92f),
                            style = TextStyle(shadow = textShadow)
                        )
                    }
                }
            }

            // Unobtrusive IG Story Lower-Third Bar for Mirror/Gym Posing (keeps full upper body & face 100% visible!)
            @Composable
            fun LowerThirdPoseStrip() {
                val stripScrim = if (isClear || usesCameraBackdrop) s.shareScrim.coerceIn(0.28f, 0.85f) else 0f
                val fill = if (s.shareWhite) Color(0xFF0A0B0F).copy(alpha = stripScrim) else Color.White.copy(alpha = (stripScrim + 0.14f).coerceAtMost(0.92f))
                val stroke = if (s.shareWhite) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)
                val badgeTitle = s.shareCustomHeadline.trim().ifBlank {
                    when {
                        s.shareSource == "Rest Day" -> "REST DAY"
                        journalSummary != null -> journalSummary.split.badge
                        else -> rawHeadline
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape((16 * scale).dp))
                        .background(fill)
                        .border(0.75.dp, stroke, RoundedCornerShape((16 * scale).dp))
                        .padding(horizontal = (12 * scale).dp, vertical = (10 * scale).dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((5 * scale).dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy((5 * scale).dp)
                            ) {
                                Box(Modifier.size((5 * scale).dp).clip(CircleShape).background(accentFill))
                                Text(
                                    badgeTitle.uppercase(),
                                    fontFamily = tamoType.mono,
                                    fontSize = (9f * scale).sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (1.0f * scale).sp,
                                    color = foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(shadow = textShadow)
                                )
                                if (s.shareShowDayCount) {
                                    Text(
                                        "· DAY $dayNumber",
                                        fontFamily = tamoType.mono,
                                        fontSize = (8.5f * scale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentInk,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (s.shareBrand) {
                                Text(
                                    "TAMO.",
                                    fontFamily = tamoType.dots,
                                    fontSize = (9.5f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (1.3f * scale).sp,
                                    color = foreground.copy(alpha = 0.85f)
                                )
                            }
                        }
                        val bottomMetrics = effectiveMetrics.take(3)
                        if (bottomMetrics.isNotEmpty()) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((8 * scale).dp)) {
                                bottomMetrics.forEach { m ->
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((1 * scale).dp)) {
                                        Text(
                                            m.label.uppercase(),
                                            fontFamily = tamoType.mono,
                                            fontSize = (6.8f * scale).coerceAtLeast(6.5f).sp,
                                            color = foreground.copy(alpha = 0.65f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (m.unit.isBlank()) m.value else "${m.value} ${m.unit}",
                                            fontFamily = titleFontFamily,
                                            fontSize = (12.5f * scale * compactMul).sp,
                                            fontWeight = FontWeight.Black,
                                            color = foreground,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showBodyMapVisual) {
                        val stickerDarkSurface = if (isClear || usesCameraBackdrop) s.shareWhite else !lightStudioCard
                        AnatomicalStickerSilhouette(
                            female = femaleBodyMap,
                            primaryRegions = bodyRegionsPrimary,
                            secondaryRegions = bodyRegionsSecondary,
                            preferBack = if (s.shareBodyMapSide == "Back") true else if (s.shareBodyMapSide == "Front") false else preferBack,
                            darkSurface = stickerDarkSurface,
                            accentOverride = accentFill,
                            anatomyFinish = anatomyFinish,
                            showStriations = anatomyFibers,
                            buildOverride = anatomyBuild,
                            modifier = Modifier.size(width = (30 * scale).dp, height = (68 * scale).dp)
                        )
                    } else if (route.isNotEmpty()) {
                        ShareRouteView(route, accentFill, foreground, Modifier.size((46 * scale).dp))
                    }
                }
            }

            // ==========================================================
            // 1. EDITORIAL PHOTO JOURNAL LAYOUT (Screenshots 4–7 Look!)
            // ==========================================================
            if (isEditorial && hasPhoto) {
                val frameBg = if (s.shareWhite) Color(0xFF0A0B0E) else Color(0xFFEDE9DE)
                val cardPad = ((if (isSquare) 12f else 16f) * scale).dp
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(frameBg)
                        .padding(cardPad),
                    verticalArrangement = Arrangement.spacedBy((10 * scale * compactMul).dp)
                ) {
                    // Framed Rounded Top Photo Container (with pinch/pan crop + caption!)
                    val photoWeight = if (isSquare) 0.48f else 0.54f
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .weight(photoWeight)
                            .clip(RoundedCornerShape((12 * scale).dp))
                            .border(0.75.dp, foreground.copy(alpha = 0.14f), RoundedCornerShape((12 * scale).dp))
                            .background(Color(0xFF121318))
                    ) {
                        val photoRatio = image.width.toFloat() / image.height.coerceAtLeast(1)
                        val frameRatio = (maxWidth / maxHeight.coerceAtLeast(1.dp)).coerceAtLeast(0.1f)
                        val baseWidth = if (photoRatio > frameRatio) maxHeight * photoRatio else maxWidth
                        val baseHeight = baseWidth / photoRatio
                        val density = LocalDensity.current
                        val frameWidth = with(density) { maxWidth.toPx() }
                        val frameHeight = with(density) { maxHeight.toPx() }
                        val limits = sharePhotoPanLimits(photoRatio, frameRatio, s.sharePhotoZoom)

                        Image(
                            image,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            colorFilter = colorFilter,
                            modifier = Modifier
                                .requiredSize(baseWidth, baseHeight)
                                .align(Alignment.Center)
                                .graphicsLayer {
                                    scaleX = if (s.sharePhotoFlipped) -s.sharePhotoZoom else s.sharePhotoZoom
                                    scaleY = s.sharePhotoZoom
                                    translationX = s.sharePhotoX.coerceIn(-limits.first, limits.first) * frameWidth
                                    translationY = s.sharePhotoY.coerceIn(-limits.second, limits.second) * frameHeight
                                }
                        )
                        if (interactive) {
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .pointerInput(image, s.shareRatio) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            val nextZoom = (s.sharePhotoZoom * zoom).coerceIn(1f, 3f)
                                            val activeLimits = sharePhotoPanLimits(photoRatio, frameRatio, nextZoom)
                                            s.sharePhotoZoom = nextZoom
                                            s.sharePhotoX = if (activeLimits.first == 0f) 0f else (s.sharePhotoX + pan.x / frameWidth).coerceIn(-activeLimits.first, activeLimits.first)
                                            s.sharePhotoY = if (activeLimits.second == 0f) 0f else (s.sharePhotoY + pan.y / frameHeight).coerceIn(-activeLimits.second, activeLimits.second)
                                        }
                                    }
                            )
                        }
                        // Floating editorial badge in photo top-left corner (e.g., PUSH DAY · DAY 12)
                        val splitBadgeText = journalSummary?.split?.badge ?: s.shareSource.uppercase()
                        Row(
                            Modifier
                                .align(Alignment.TopStart)
                                .padding((9 * scale).dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(0.75.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                .padding(horizontal = (9 * scale).dp, vertical = (4 * scale).dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((5 * scale).dp)
                        ) {
                            Box(Modifier.size((5 * scale).dp).clip(CircleShape).background(accentFill))
                            Text(
                                if (s.shareShowDayCount) "$splitBadgeText · DAY $dayNumber" else splitBadgeText,
                                fontFamily = tamoType.mono,
                                fontSize = (7.8f * scale).coerceAtLeast(7f).sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (1.0f * scale).sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        if (s.shareCustomCaption.isNotBlank()) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))))
                                    .padding(horizontal = (12 * scale).dp, vertical = (10 * scale).dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    s.shareCustomCaption,
                                    color = Color.White,
                                    fontSize = (10.5f * scale).sp,
                                    fontStyle = FontStyle.Italic,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.7f), Offset(0f, 1f), 4f))
                                )
                            }
                        }
                    }

                    // Lower Journal Metadata & Breakdown (Screenshots 4–7 Aesthetic)
                    Column(
                        Modifier.fillMaxWidth().weight(1f - photoWeight),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy((5 * scale * compactMul).dp)) {
                            IdentityHeaderBar(compact = true)
                            if (s.shareShowDate) {
                                Text(
                                    formattedDate,
                                    fontFamily = tamoType.mono,
                                    fontSize = (8.5f * scale).coerceAtLeast(7.5f).sp,
                                    letterSpacing = (1.1f * scale).sp,
                                    color = foreground.copy(alpha = 0.56f)
                                )
                            }
                            Text(
                                rawHeadline,
                                fontFamily = titleFontFamily,
                                fontSize = titleSize.sp,
                                lineHeight = (titleSize * 1.12f).sp,
                                fontWeight = FontWeight.Bold,
                                color = foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            // Clean 3-column tabular metrics row with crisp vertical hairline separators
                            val topStrip = effectiveMetrics.take(3)
                            if (topStrip.isNotEmpty()) {
                                Row(
                                    Modifier.fillMaxWidth().padding(top = (2 * scale).dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    topStrip.forEachIndexed { idx, m ->
                                        if (idx > 0) {
                                            Box(
                                                Modifier
                                                    .padding(horizontal = (8 * scale).dp)
                                                    .width(0.75.dp)
                                                    .height((22 * scale).dp)
                                                    .background(foreground.copy(alpha = 0.16f))
                                            )
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((1.5f * scale).dp)) {
                                            Text(
                                                m.label.uppercase(),
                                                fontFamily = tamoType.mono,
                                                fontSize = (7.2f * scale).coerceAtLeast(6.8f).sp,
                                                letterSpacing = (0.8f * scale).sp,
                                                color = foreground.copy(alpha = 0.54f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                if (m.unit.isBlank()) m.value else "${m.value} ${m.unit}",
                                                fontFamily = tamoType.heading,
                                                fontSize = (14f * scale * compactMul).sp,
                                                fontWeight = FontWeight.Black,
                                                color = foreground,
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Crisp Hairline Exercise Rows (Leg Press       4,400 KG)
                            val lines = journalSummary?.exerciseLines.orEmpty().take(if (isSquare) 2 else 3)
                            if (s.shareShowBreakdown && lines.isNotEmpty()) {
                                HorizontalDivider(Modifier.padding(vertical = (3 * scale).dp), color = foreground.copy(alpha = 0.14f))
                                Column(verticalArrangement = Arrangement.spacedBy((3.5f * scale).dp)) {
                                    lines.forEach { ex ->
                                        val rightVal = if (ex.volumeKg > 0.0) {
                                            "${formatVolume(ex.volumeKg, wUnit)} ${wUnit.uppercase()}"
                                        } else {
                                            "${ex.workingSets} sets"
                                        }
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                ex.name,
                                                fontFamily = tamoType.body,
                                                fontSize = (10.5f * scale * compactMul).sp,
                                                color = foreground.copy(alpha = 0.90f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(Modifier.width((8 * scale).dp))
                                            Text(
                                                rightVal,
                                                fontFamily = tamoType.mono,
                                                fontSize = (9.5f * scale * compactMul).sp,
                                                color = foreground.copy(alpha = 0.62f),
                                                style = TextStyle(fontFeatureSettings = "tnum"),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            FooterBrand(center = false)
                            if (showBodyMapVisual && !isSquare) {
                                AnatomicalStickerSilhouette(
                                    female = femaleBodyMap,
                                    primaryRegions = bodyRegionsPrimary,
                                    secondaryRegions = bodyRegionsSecondary,
                                    preferBack = if (s.shareBodyMapSide == "Back") true else if (s.shareBodyMapSide == "Front") false else preferBack,
                                    darkSurface = cardDark,
                                    accentOverride = accentFill,
                                    anatomyFinish = anatomyFinish,
                                    showStriations = anatomyFibers,
                                    buildOverride = anatomyBuild,
                                    modifier = Modifier.size(width = (28 * scale).dp, height = (63 * scale).dp)
                                )
                            } else if (route.isNotEmpty()) {
                                ShareRouteView(route, accentFill, foreground, Modifier.size((42 * scale).dp))
                            }
                        }
                    }
                }
                return@BoxWithConstraints
            }

            // ==========================================================
            // 2. CAMERA OR FULL-BLEED PHOTO OVERLAY MODE
            // ==========================================================
            if (usesCameraBackdrop) {
                if (s.shareOverlayAnchor == "Off") {
                    return@BoxWithConstraints
                }
                val safeZoomPad = if (isSquare) 44f else 54f
                val effectiveAnchor = s.shareOverlayAnchor
                if (effectiveAnchor == "Bottom" && (isSideLayout || isStickerLayout || s.shareLayout == "Stacked")) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = pad)
                            .padding(top = ((if (isSquare) 12f else 18f) * scale).dp, bottom = safeZoomPad.dp)
                    ) {
                        if (s.shareCustomCaption.isNotBlank() && isFullBleedPhoto) {
                            Text(
                                s.shareCustomCaption,
                                color = Color.White,
                                fontSize = (11.5f * scale).sp,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                style = TextStyle(shadow = textShadow),
                                modifier = Modifier.align(Alignment.TopCenter)
                            )
                        }
                        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                            LowerThirdPoseStrip()
                        }
                    }
                    return@BoxWithConstraints
                }
                if (isSideLayout || effectiveAnchor in setOf("Left", "Right")) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = ((if (isSquare) 12f else 16f) * scale).dp)
                            .padding(top = ((if (isSquare) 14f else 22f) * scale).dp, bottom = safeZoomPad.dp)
                    ) {
                        val railAlign = if (effectiveAnchor == "Right") Alignment.TopEnd else Alignment.TopStart
                        Box(Modifier.align(railAlign)) {
                            MirrorRailCluster()
                        }
                        if (s.shareCustomCaption.isNotBlank() && isFullBleedPhoto) {
                            Text(
                                s.shareCustomCaption,
                                color = Color.White,
                                fontSize = (11f * scale).sp,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                style = TextStyle(shadow = textShadow),
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                    return@BoxWithConstraints
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = pad)
                        .padding(top = ((if (isSquare) 12f else 18f) * scale).dp, bottom = safeZoomPad.dp),
                    verticalArrangement = Arrangement.spacedBy((6 * scale).dp)
                ) {
                    if (s.shareCustomCaption.isNotBlank() && isFullBleedPhoto) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Text(
                                s.shareCustomCaption,
                                color = Color.White,
                                fontSize = (11.5f * scale).sp,
                                fontStyle = FontStyle.Italic,
                                textAlign = TextAlign.Center,
                                style = TextStyle(shadow = textShadow)
                            )
                        }
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        val density = LocalDensity.current
                        var overlayHeightPx by remember { mutableFloatStateOf(0f) }
                        val overlayHeightDp = with(density) { overlayHeightPx.toDp() }
                        val travel = (maxHeight - overlayHeightDp).coerceAtLeast(0.dp)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .offset(y = travel * s.sharePosition)
                                .onSizeChanged { overlayHeightPx = it.height.toFloat() }
                        ) {
                            val inner = @Composable {
                                if (isStickerLayout) {
                                    BuiltStickerCluster()
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy((8 * scale * compactMul).dp)) {
                                        IdentityHeaderBar(compact = true)
                                        Text(
                                            rawHeadline,
                                            fontFamily = titleFontFamily,
                                            fontSize = titleSize.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = foreground,
                                            style = TextStyle(shadow = textShadow),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (effectiveMetrics.isNotEmpty()) {
                                            ShareHeroMetricView(effectiveMetrics.first(), foreground, (heroSize * 0.85f).sp, scale * compactMul, !isGridLayout, textShadow)
                                            val rest = effectiveMetrics.drop(1).take(if (isSquare) 2 else 4)
                                            if (rest.isNotEmpty()) {
                                                rest.chunked(2).forEach { pair ->
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)) {
                                                        pair.forEach { m ->
                                                            Box(Modifier.weight(1f)) {
                                                                ShareSecondaryMetricView(m, foreground, subSize.sp, scale * compactMul, !isGridLayout && pair.size == 1, textShadow)
                                                            }
                                                        }
                                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (!s.shareWhite && !isStickerLayout) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape((16 * scale).dp))
                                        .background(glassBg)
                                        .border(0.75.dp, glassBorder, RoundedCornerShape((16 * scale).dp))
                                        .padding((14 * scale).dp)
                                ) { inner() }
                            } else inner()
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((3 * scale).dp)
                    ) {
                        if (s.shareCharacter) Avatar(s.appearance, (72 * scale * compactMul).dp, idle = false)
                        FooterBrand(center = true)
                    }
                }
                return@BoxWithConstraints
            }

            // ==========================================================
            // 3. STUDIO GRAPHIC CARDS (Editorial no-photo, Obsidian, Minimal, Hero, Sticker)
            // ==========================================================
            val centerAll = !isGridLayout && !isEditorial && !isObsidian
            val vPad = ((if (isSquare) 14f else 22f) * scale).dp
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = pad, vertical = vPad),
                horizontalAlignment = if (centerAll) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(((if (isSquare) 8f else 12f) * scale * compactMul).dp)
            ) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = if (isClear && isSideLayout) Alignment.TopStart else Alignment.Center) {
                    if (isClear && isSideLayout) {
                        MirrorRailCluster()
                    } else if (isClear && isStickerLayout) {
                        BuiltStickerCluster()
                    } else if (isHero) {
                        Column(
                            Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(((if (isSquare) 8f else 12f) * scale * compactMul).dp)
                        ) {
                            IdentityHeaderBar()
                            if (rankSnapshot != null) {
                                TamoRankEmblem(rankSnapshot.tier, rankSnapshot.division, size = (44 * scale * compactMul).dp)
                            }
                            if (s.shareCharacter) {
                                val avSize = (if (isSquare) 74f else 108f * scale * compactMul).dp
                                Box(Modifier.size(avSize * 1.24f), contentAlignment = Alignment.Center) {
                                    Canvas(Modifier.matchParentSize()) {
                                        val ring1 = accentFill.copy(alpha = 0.24f)
                                        val ring2 = foreground.copy(alpha = 0.12f)
                                        drawCircle(ring1, size.minDimension * 0.48f, style = Stroke(1.2f * scale))
                                        drawCircle(ring2, size.minDimension * 0.36f, style = Stroke(0.8f * scale))
                                    }
                                    Avatar(s.appearance, avSize, idle = false)
                                }
                            }
                            Text(
                                rawHeadline,
                                fontFamily = titleFontFamily,
                                fontSize = titleSize.sp,
                                fontWeight = FontWeight.Bold,
                                color = foreground,
                                textAlign = TextAlign.Center
                            )
                            if (effectiveMetrics.isNotEmpty()) {
                                ShareHeroMetricView(effectiveMetrics.first(), foreground, heroSize.sp, scale * compactMul, true, textShadow)
                                val rest = effectiveMetrics.drop(1).take(4)
                                if (rest.isNotEmpty()) {
                                    HorizontalDivider(color = foreground.copy(alpha = 0.16f))
                                    rest.chunked(2).forEach { pair ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)) {
                                            pair.forEach { m ->
                                                Box(Modifier.weight(1f)) { ShareSecondaryMetricView(m, foreground, subSize.sp, scale * compactMul, pair.size == 1, textShadow) }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isStickerLayout) {
                        BuiltStickerCluster()
                    } else {
                        val cardFill = when {
                            isClear && s.shareScrim >= 0.4f -> glassBg
                            isClear -> Color.Transparent
                            isMinimal -> Color.Transparent
                            lightStudioCard -> Color.White
                            else -> Color(0xFF13141A)
                        }
                        val cardBorder = when {
                            isClear && s.shareScrim >= 0.4f -> glassBorder
                            isClear -> Color.Transparent
                            isMinimal -> Color.Transparent
                            lightStudioCard -> Color.Black.copy(alpha = 0.12f)
                            else -> Color(0xFF282A35)
                        }
                        val cardShape = RoundedCornerShape(
                            (when (s.shareFrame) { "Editorial" -> 10f; "Minimal" -> 20f; else -> 16f } * scale).dp
                        )
                        val innerPad = if (isMinimal || (isClear && cardFill == Color.Transparent)) 0.dp else ((if (isSquare) 12f else 16f) * scale).dp

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .let { m -> if (cardFill != Color.Transparent) m.clip(cardShape).background(cardFill).border(1.dp, cardBorder, cardShape) else m }
                                .padding(innerPad),
                            verticalArrangement = Arrangement.spacedBy(((if (isSquare) 7f else 11f) * scale * compactMul).dp)
                        ) {
                            if (isMinimal) HorizontalDivider(color = foreground.copy(alpha = 0.2f))

                            // Bracket Tag + Date Row
                            val bracketSource = when (s.shareSource) {
                                "Outdoor activity" -> if (route.isNotEmpty()) "TRAIL" else "ACTIVITY"
                                "Bukang-Liwayway" -> "HUNT"
                                else -> s.shareSource.uppercase()
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy((6 * scale).dp)
                                ) {
                                    if (isObsidian) {
                                        Box(Modifier.width((3 * scale).dp).height((11 * scale).dp).clip(CircleShape).background(accentFill))
                                    }
                                    Text(
                                        "[ TAMO · $bracketSource ]",
                                        fontFamily = tamoType.mono,
                                        fontSize = (8.2f * scale).coerceAtLeast(7.2f).sp,
                                        letterSpacing = (0.9f * scale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentInk,
                                        style = TextStyle(shadow = textShadow),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (s.shareShowDate && !isClear) {
                                    Spacer(Modifier.width((8 * scale).dp))
                                    Text(
                                        formattedDate,
                                        fontFamily = tamoType.mono,
                                        fontSize = (8 * scale).coerceAtLeast(7f).sp,
                                        color = foreground.copy(alpha = 0.56f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            IdentityHeaderBar(compact = true)

                            // Title + Optional Rank Emblem / Route / Anatomical Body Map Header
                            if (rankSnapshot != null && s.shareSource == "Rank") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((12 * scale).dp), verticalAlignment = Alignment.CenterVertically) {
                                    TamoRankEmblem(rankSnapshot.tier, rankSnapshot.division, size = (50 * scale * compactMul).dp)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((2 * scale).dp)) {
                                        Text("COMPETITIVE RANK", fontFamily = tamoType.mono, fontSize = (8 * scale).sp, color = accentInk, fontWeight = FontWeight.Bold)
                                        Text(rankSnapshot.displayTitle, fontFamily = titleFontFamily, fontSize = titleSize.sp, fontWeight = FontWeight.Black, color = foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            } else if (journalSummary != null && s.shareSource == "Workout") {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        rawHeadline,
                                        fontFamily = titleFontFamily,
                                        fontSize = titleSize.sp,
                                        lineHeight = (titleSize * 1.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = foreground,
                                        style = TextStyle(shadow = textShadow),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width((8 * scale).dp))
                                    Text(
                                        journalSummary.split.badge,
                                        fontFamily = tamoType.mono,
                                        fontSize = (7.5f * scale).coerceAtLeast(7f).sp,
                                        letterSpacing = (0.8f * scale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accentInk,
                                        modifier = Modifier.padding(top = (4 * scale).dp)
                                    )
                                }
                            } else if (s.shareSource == "Rest Day") {
                                Column(verticalArrangement = Arrangement.spacedBy((4 * scale).dp)) {
                                    Row(
                                        Modifier
                                            .clip(CircleShape)
                                            .background(accentFill.copy(alpha = 0.16f))
                                            .border(0.75.dp, accentFill.copy(alpha = 0.45f), CircleShape)
                                            .padding(horizontal = (9 * scale).dp, vertical = (3 * scale).dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy((5 * scale).dp)
                                    ) {
                                        Box(Modifier.size((5 * scale).dp).clip(CircleShape).background(accentFill))
                                        Text(
                                            "RECOVERY & REBUILD",
                                            fontFamily = tamoType.mono,
                                            fontSize = (7.5f * scale).coerceAtLeast(7f).sp,
                                            letterSpacing = (1.0f * scale).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentInk
                                        )
                                    }
                                    Text(
                                        rawHeadline,
                                        fontFamily = titleFontFamily,
                                        fontSize = titleSize.sp,
                                        lineHeight = (titleSize * 1.12f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = foreground,
                                        style = TextStyle(shadow = textShadow),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        s.shareCustomCaption.ifBlank { "Recovery builds the next PR." },
                                        fontSize = (10.5f * scale).sp,
                                        fontStyle = FontStyle.Italic,
                                        color = foreground.copy(alpha = 0.68f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    rawHeadline,
                                    fontFamily = titleFontFamily,
                                    fontSize = titleSize.sp,
                                    lineHeight = (titleSize * 1.12f).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = foreground,
                                    style = TextStyle(shadow = textShadow),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Centerpiece Visual Strip: Dual/Single Body Map OR GPS Trail
                            if (showBodyMapVisual && (!isSquare || s.shareSource == "Body Map")) {
                                val dualBody = s.shareBodyMapSide == "Dual" || (s.shareBodyMapSide == "Auto" && (
                                    s.shareSource == "Body Map" ||
                                        ((bodyRegionsPrimary + bodyRegionsSecondary).any { it in setOf(FlexMuscleRegion.Chest, FlexMuscleRegion.Quadriceps, FlexMuscleRegion.Abs, FlexMuscleRegion.Shoulders, FlexMuscleRegion.Arms) } &&
                                            (bodyRegionsPrimary + bodyRegionsSecondary).any { it in setOf(FlexMuscleRegion.Back, FlexMuscleRegion.Glutes, FlexMuscleRegion.Hamstrings, FlexMuscleRegion.Calves) })
                                    ))
                                val squareBodyScale = if (isSquare) 0.78f else 1f
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape((10 * scale).dp))
                                        .background(
                                            Brush.radialGradient(
                                                listOf(accentFill.copy(alpha = 0.08f), foreground.copy(alpha = 0.04f))
                                            )
                                        )
                                        .border(0.75.dp, foreground.copy(alpha = 0.12f), RoundedCornerShape((10 * scale).dp))
                                        .padding(vertical = (10 * scale * squareBodyScale).dp, horizontal = (8 * scale * squareBodyScale).dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (dualBody) {
                                        val figW = 48f * scale * squareBodyScale * anatomyScaleMul.coerceAtMost(1.12f)
                                        val figH = 108f * scale * squareBodyScale * anatomyScaleMul.coerceAtMost(1.12f)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("FRONT", fontFamily = tamoType.mono, fontSize = (7 * scale).sp, color = foreground.copy(alpha = 0.55f))
                                            AnatomicalStickerSilhouette(femaleBodyMap, bodyRegionsPrimary, bodyRegionsSecondary, preferBack = false, darkSurface = !lightStudioCard, accentOverride = accentFill, anatomyFinish = anatomyFinish, showStriations = anatomyFibers, buildOverride = anatomyBuild, modifier = Modifier.size(figW.dp, figH.dp))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("BACK", fontFamily = tamoType.mono, fontSize = (7 * scale).sp, color = foreground.copy(alpha = 0.55f))
                                            AnatomicalStickerSilhouette(femaleBodyMap, bodyRegionsPrimary, bodyRegionsSecondary, preferBack = true, darkSurface = !lightStudioCard, accentOverride = accentFill, anatomyFinish = anatomyFinish, showStriations = anatomyFibers, buildOverride = anatomyBuild, modifier = Modifier.size(figW.dp, figH.dp))
                                        }
                                    } else {
                                        val figW = 48f * scale * anatomyScaleMul.coerceAtMost(1.15f)
                                        val figH = 108f * scale * anatomyScaleMul.coerceAtMost(1.15f)
                                        AnatomicalStickerSilhouette(
                                            female = femaleBodyMap,
                                            primaryRegions = bodyRegionsPrimary,
                                            secondaryRegions = bodyRegionsSecondary,
                                            preferBack = if (s.shareBodyMapSide == "Back") true else if (s.shareBodyMapSide == "Front") false else preferBack,
                                            darkSurface = !lightStudioCard,
                                            accentOverride = accentFill,
                                            anatomyFinish = anatomyFinish,
                                            showStriations = anatomyFibers,
                                            buildOverride = anatomyBuild,
                                            modifier = Modifier.size(figW.dp, figH.dp)
                                        )
                                        Column(Modifier.weight(1f).padding(start = (10 * scale).dp), verticalArrangement = Arrangement.spacedBy((4 * scale).dp)) {
                                            Text("PRIMARY TARGETS", fontFamily = tamoType.mono, fontSize = (7.5f * scale).sp, color = accentInk, fontWeight = FontWeight.Bold)
                                            Text(
                                                bodyRegionsPrimary.joinToString(" · ") { it.title }.ifBlank { "Full Body" },
                                                fontSize = (11 * scale).sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = foreground,
                                                maxLines = 2
                                            )
                                            if (bodyRegionsSecondary.isNotEmpty()) {
                                                Text(
                                                    "Support: " + bodyRegionsSecondary.joinToString(", ") { it.title },
                                                    fontSize = (9.5f * scale).sp,
                                                    color = foreground.copy(alpha = 0.65f),
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (route.isNotEmpty()) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height((90 * scale * compactMul).dp)
                                        .clip(RoundedCornerShape((10 * scale).dp))
                                        .background(foreground.copy(alpha = 0.05f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ShareRouteView(route, accentFill, foreground, Modifier.size((84 * scale * compactMul).dp))
                                }
                            }

                            // Hero + 2x2 Metrics Grid (compact 3-col strip when exercise breakdown rows are shown so exercises never clip!)
                            val lines = journalSummary?.exerciseLines.orEmpty().take(if (isSquare) 2 else 3)
                            if (effectiveMetrics.isNotEmpty()) {
                                if (hasBreakdownRows && lines.isNotEmpty()) {
                                    val compactStrip = effectiveMetrics.take(3)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((10 * scale).dp)) {
                                        compactStrip.forEach { m ->
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((1.5f * scale).dp)) {
                                                Text(
                                                    m.label.uppercase(),
                                                    fontFamily = tamoType.mono,
                                                    fontSize = (7.5f * scale).coerceAtLeast(7f).sp,
                                                    letterSpacing = (0.7f * scale).sp,
                                                    color = foreground.copy(alpha = 0.56f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    if (m.unit.isBlank()) m.value else "${m.value} ${m.unit}",
                                                    fontFamily = titleFontFamily,
                                                    fontSize = (14.5f * scale * compactMul).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = foreground,
                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    val hero = effectiveMetrics.first()
                                    Column(verticalArrangement = Arrangement.spacedBy((2 * scale).dp)) {
                                        Text(
                                            hero.label.uppercase(),
                                            fontFamily = tamoType.mono,
                                            color = foreground.copy(alpha = 0.66f),
                                            fontSize = (8.5f * scale).coerceAtLeast(7.5f).sp,
                                            letterSpacing = (0.9f * scale).sp,
                                            style = TextStyle(shadow = textShadow)
                                        )
                                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy((4 * scale).dp)) {
                                            Text(
                                                hero.value,
                                                fontFamily = titleFontFamily,
                                                fontSize = heroSize.sp,
                                                fontWeight = FontWeight.Black,
                                                color = foreground,
                                                style = TextStyle(shadow = textShadow, fontFeatureSettings = "tnum"),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (hero.unit.isNotBlank()) {
                                                Text(
                                                    hero.unit,
                                                    fontFamily = tamoType.heading,
                                                    fontSize = (heroSize * 0.45f).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accentInk,
                                                    modifier = Modifier.padding(bottom = (4 * scale).dp)
                                                )
                                            }
                                        }
                                    }

                                    val rest = effectiveMetrics.drop(1).take(if (isSquare) 2 else 4)
                                    if (rest.isNotEmpty()) {
                                        HorizontalDivider(color = foreground.copy(alpha = 0.14f))
                                        rest.chunked(2).forEach { pair ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy((8 * scale).dp)) {
                                                pair.forEach { m ->
                                                    val tileBg = if (isObsidian) foreground.copy(alpha = if (cardDark) 0.055f else 0.045f) else Color.Transparent
                                                    val tileShape = RoundedCornerShape((8 * scale).dp)
                                                    Box(
                                                        Modifier
                                                            .weight(1f)
                                                            .let { mod ->
                                                                if (isObsidian) mod
                                                                    .clip(tileShape)
                                                                    .background(tileBg)
                                                                    .border(0.6.dp, foreground.copy(alpha = 0.09f), tileShape)
                                                                    .padding(horizontal = (8 * scale).dp, vertical = (6 * scale).dp)
                                                                else mod
                                                            }
                                                    ) {
                                                        ShareSecondaryMetricView(m, foreground, subSize.sp, scale * compactMul, false, textShadow)
                                                    }
                                                }
                                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Text("Log a workout or move session to display metrics.", color = foreground.copy(alpha = 0.68f), fontSize = (11.5f * scale).sp)
                            }

                            // Exercise Breakdown Rows
                            if (s.shareShowBreakdown && lines.isNotEmpty()) {
                                HorizontalDivider(color = foreground.copy(alpha = 0.14f))
                                Column(verticalArrangement = Arrangement.spacedBy((3.5f * scale).dp)) {
                                    lines.forEach { ex ->
                                        val rightVal = if (ex.volumeKg > 0.0) "${formatVolume(ex.volumeKg, wUnit)} ${wUnit.uppercase()}" else "${ex.workingSets} sets"
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(ex.name, fontSize = (10.5f * scale * compactMul).sp, color = foreground.copy(alpha = 0.88f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width((6 * scale).dp))
                                            Text(rightVal, fontFamily = tamoType.mono, fontSize = (9.5f * scale * compactMul).sp, color = foreground.copy(alpha = 0.62f), style = TextStyle(fontFeatureSettings = "tnum"))
                                        }
                                    }
                                }
                            }

                            if (s.shareCharacter && !isSquare) {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Avatar(s.appearance, (64 * scale * compactMul).dp, idle = false)
                                }
                            }

                            if (isMinimal) HorizontalDivider(color = foreground.copy(alpha = 0.2f))
                        }
                    }
                }

                Box(Modifier.fillMaxWidth(), contentAlignment = if (centerAll) Alignment.Center else Alignment.CenterStart) {
                    FooterBrand(center = centerAll)
                }
            }
        }
    }
}
