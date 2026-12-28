package com.example.tamo.character

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AppearanceSaver = listSaver<CharacterAppearance, String>(
    save = { it.keys() }, restore = { CharacterAppearance.fromKeys(it) },
)

@Composable
fun CharacterEditor(
    dark: Boolean,
    onThemeChange: () -> Unit,
    initialAppearance: CharacterAppearance = CharacterAppearance(),
    initialStep: Int = 0,
    level: Int = 1,
    characterName: String? = null,
    onCharacterNameChange: ((String) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onFinished: ((CharacterAppearance) -> Unit)? = null,
    onExit: (() -> Unit)? = null,
    stepLabel: String? = null,
    onSkip: (() -> Unit)? = null,
) {
    var draft by rememberSaveable(stateSaver = AppearanceSaver) { mutableStateOf(initialAppearance) }
    var saved by rememberSaveable(stateSaver = AppearanceSaver) { mutableStateOf(CharacterAppearance()) }
    var step by rememberSaveable { mutableIntStateOf(initialStep) }
    var resetDialog by rememberSaveable { mutableStateOf(false) }
    var exitConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var replaceShopDialog by remember { mutableStateOf<(() -> Unit)?>(null) }
    val completed = step == 4
    val reviewing = step >= 3
    val appearance = if (completed) saved else draft
    val hasChanges = draft != initialAppearance
    val scroll = rememberScrollState()
    fun requestExit() {
        if (hasChanges && onExit != null) exitConfirmDialog = true else onExit?.invoke()
    }
    CharacterBackHandler(enabled = step > 0 || onExit != null) {
        if (step == 0) requestExit()
        else if (completed) { draft = saved; step = 0 } else step -= 1
    }
    LaunchedEffect(step) { scroll.scrollTo(0) }

    fun applyStarterEdit(edit: () -> Unit) {
        val hasShopGear = draft.costume != CostumeStyle.None || draft.shopTop != ShopTop.None ||
            draft.shopBottom != ShopBottom.None || draft.shopShoes != ShopShoes.None
        if (hasShopGear) replaceShopDialog = edit else edit()
    }

    if (resetDialog) {
        AlertDialog(onDismissRequest = { resetDialog = false },
            title = { Text("Reset this character?") },
            text = { Text("Restore the ${draft.type.label.lowercase()} starter appearance and outfit.") },
            confirmButton = { TextButton(onClick = {
                draft = CharacterAppearance.starter(draft.type); resetDialog = false
            }) { Text("Reset character") } },
            dismissButton = { TextButton(onClick = { resetDialog = false }) { Text("Keep editing") } })
    }
    if (exitConfirmDialog) {
        AlertDialog(onDismissRequest = { exitConfirmDialog = false },
            title = { Text("Discard character edits?") },
            text = { Text("Your unsaved appearance changes will not be applied.") },
            confirmButton = { TextButton(onClick = { exitConfirmDialog = false; onExit?.invoke() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { exitConfirmDialog = false }) { Text("Keep editing") } })
    }
    var skipConfirmDialog by remember { mutableStateOf(false) }
    if (skipConfirmDialog) {
        AlertDialog(onDismissRequest = { skipConfirmDialog = false },
            title = { Text("Skip character customization?") },
            text = { Text("Keep the default look and continue to your preferences and weekly plan.") },
            confirmButton = { TextButton(onClick = { skipConfirmDialog = false; onSkip?.invoke() }) { Text("Skip step") } },
            dismissButton = { TextButton(onClick = { skipConfirmDialog = false }) { Text("Keep editing") } })
    }
    replaceShopDialog?.let { pending ->
        AlertDialog(onDismissRequest = { replaceShopDialog = null },
            title = { Text("Switch to starter clothing?") },
            text = { Text("Changing a starter color or piece unequips your active shop clothing (it stays owned in Wardrobe).") },
            confirmButton = { TextButton(onClick = { pending(); replaceShopDialog = null }) { Text("Switch") } },
            dismissButton = { TextButton(onClick = { replaceShopDialog = null }) { Text("Cancel") } })
    }

    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        val compact = maxHeight < 640.dp || maxWidth < 330.dp
        val stageHeight = (maxHeight * if (compact) .22f else .27f).coerceIn(116.dp, 240.dp)
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (onExit != null) {
                    TextButton(onClick = { requestExit() }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (step > 0) "Exit" else "Back")
                    }
                } else {
                    Text("TAMO.", fontWeight = FontWeight.Black, fontSize = 18.sp, letterSpacing = 1.6.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (stepLabel != null) Eyebrow(stepLabel)
                    if (onSkip != null) TextButton(onClick = {
                        if (hasChanges) skipConfirmDialog = true else onSkip()
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Skip") }
                    if (onCancel != null) TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (onExit != null) "Cancel setup" else "Cancel")
                    }
                }
            }
            if (stepLabel != null) {
                val stepNum = (stepLabel.substringBefore("/").trim().toIntOrNull() ?: 4).coerceIn(1, 6)
                Row(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (i in 1..6) {
                        Box(
                            Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(if (i <= stepNum) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        )
                    }
                }
            }
            if (compact) {
                Box(Modifier.padding(vertical = 8.dp)) {
                    Eyebrow(if (completed) "CHARACTER / READY" else "CHARACTER STUDIO")
                }
            } else Column(Modifier.padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Eyebrow(if (completed) "CHARACTER / READY" else "CHARACTER STUDIO")
                Text(when {
                    completed -> "Your journey starts here."
                    reviewing -> "Looking like you."
                    step == 0 -> "Choose your character."
                    else -> "Make it yours."
                }, fontSize = if (compact) 24.sp else 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
            }
            if (step == 0) {
                Row(Modifier.fillMaxWidth().height(stageHeight).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CharacterType.entries.forEach { type ->
                        TypeCard(draft.withType(type), draft.type == type, Modifier.weight(1f).fillMaxHeight()) {
                            draft = draft.withType(type)
                        }
                    }
                }
            } else CharacterStage(appearance, stageHeight, completed, level)
            if (!reviewing) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (compact) appearance.type.label else "${appearance.type.label} / Free starter", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        TextButton(onClick = { applyStarterEdit { draft = draft.randomized() } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Randomize") }
                        TextButton(onClick = { resetDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Reset") }
                    }
                }
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Body", if (compact) "Hair" else "Hair & eyes", "Outfit").forEachIndexed { index, label ->
                        val selected = index == step
                        Column(Modifier.weight(1f).selectable(selected, onClick = { step = index }, role = Role.Tab)
                            .padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(Modifier.fillMaxWidth().height(2.dp).background(
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
                        }
                    }
                }
            } else Spacer(Modifier.height(16.dp))

            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)) {
                when (step) {
                    0 -> {
                        SectionLabel("Your starting look", "Two characters. The same free wardrobe. Make yours feel like you.")
                        Palette("Skin tone", CharacterTone.entries.map { it.label to it.color }, draft.skin.ordinal) {
                            draft = draft.copy(skin = CharacterTone.entries[it])
                        }
                    }
                    1 -> {
                        val hairstyles = HairStyle.availableFor(draft.type)
                        Text("Hairstyle", fontWeight = FontWeight.SemiBold)
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hairstyles.forEach { hair ->
                                HairCard(draft.copy(hair = hair), draft.hair == hair) { draft = draft.copy(hair = hair) }
                            }
                        }
                        Palette("Hair color", HairColor.entries.map { it.label to it.color }, draft.hairColor.ordinal) {
                            draft = draft.copy(hairColor = HairColor.entries[it])
                        }
                        Palette("Eye color", EyeColor.entries.map { it.label to it.color }, draft.eyes.ordinal) {
                            draft = draft.copy(eyes = EyeColor.entries[it])
                        }
                        Choices("Accessories", CharacterAccessory.entries.map { it.label }, draft.accessory.ordinal) {
                            draft = draft.copy(accessory = CharacterAccessory.entries[it],faceWear=FaceWear.None)
                        }
                    }
                    2 -> {
                        if(draft.costume!=CostumeStyle.None||draft.shopTop!=ShopTop.None||draft.shopBottom!=ShopBottom.None){
                            Text("Shop clothing is equipped. Choose a free starter outfit below to edit its clothing colors.",style=MaterialTheme.typography.bodySmall)
                        }
                        SectionLabel("Your free starter wardrobe", "Four outfits, all yours from day one. Change any piece below.")
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StarterOutfit.entries.forEach { outfit ->
                                StarterOutfitCard(draft.withOutfit(outfit), outfit, draft.isWearing(outfit)) {
                                    applyStarterEdit { draft = draft.withOutfit(outfit) }
                                }
                            }
                        }
                        Choices("Top", TopStyle.entries.map { it.labelFor(draft.type) }, draft.top.ordinal) {
                            applyStarterEdit { draft = draft.copy(top = TopStyle.entries[it],costume=CostumeStyle.None,shopTop=ShopTop.None) }
                        }
                        Palette("Top color", OutfitColor.entries.map { it.label to it.color }, draft.topColor.ordinal) {
                            applyStarterEdit { draft = draft.copy(topColor = OutfitColor.entries[it],costume=CostumeStyle.None,shopTop=ShopTop.None) }
                        }
                        Choices("Bottom", BottomStyle.entries.map { it.labelFor(draft.type) }, draft.bottom.ordinal) {
                            applyStarterEdit { draft = draft.copy(bottom = BottomStyle.entries[it],costume=CostumeStyle.None,shopBottom=ShopBottom.None) }
                        }
                        Palette("Bottom color", OutfitColor.entries.map { it.label to it.color }, draft.bottomColor.ordinal) {
                            applyStarterEdit { draft = draft.copy(bottomColor = OutfitColor.entries[it],costume=CostumeStyle.None,shopBottom=ShopBottom.None) }
                        }
                        Palette("Shoes", OutfitColor.entries.map { it.label to it.color }, draft.shoeColor.ordinal) {
                            applyStarterEdit { draft = draft.copy(shoeColor = OutfitColor.entries[it],costume=CostumeStyle.None,shopShoes=ShopShoes.None) }
                        }
                    }
                    else -> {
                        SectionLabel(if (completed) "Meet your companion." else "One last look.",
                            if (completed) "Your character is saved for this preview session. Train. Grow. Repeat."
                            else "Review your character, then make it official.")
                        DetailRow("Character", "${appearance.type.label} / ${appearance.skin.label}")
                        DetailRow("Hair & eyes", "${appearance.hair.label} / ${appearance.hairColor.label} / ${appearance.eyes.label}")
                        if (appearance.costume != CostumeStyle.None) {
                            DetailRow("Costume", "${appearance.costume.name} (Shop)")
                        } else {
                            DetailRow("Top", if (appearance.shopTop != ShopTop.None) "${appearance.shopTop.name} (Shop)" else "${appearance.topColor.label} ${appearance.top.labelFor(appearance.type).lowercase()}")
                            DetailRow("Bottom", if (appearance.shopBottom != ShopBottom.None) "${appearance.shopBottom.name} (Shop)" else "${appearance.bottomColor.label} ${appearance.bottom.labelFor(appearance.type).lowercase()}")
                            DetailRow("Shoes", if (appearance.shopShoes != ShopShoes.None) "${appearance.shopShoes.name} (Shop)" else appearance.shoeColor.label)
                        }
                        DetailRow("Accessory", appearance.accessory.label)
                        if (!completed) TextButton(onClick = { step = 0 }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Edit appearance") }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (step in 1..3) {
                    OutlinedButton(onClick = { step -= 1 }, shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
                }
                Button(onClick = {
                    when (step) {
                        3 -> { saved = draft; if (onFinished != null) onFinished(draft) else step = 4 }
                        4 -> { draft = saved; step = 0 }
                        else -> step += 1
                    }
                }, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = CircleShape) {
                    Text(when (step) { 0 -> "Next: Hair"; 1 -> "Next: Outfit"; 2 -> "Review character"; 3 -> "Save character"; else -> "Edit character" })
                }
            }
        }
    }
}

@Composable
private fun CharacterStage(appearance: CharacterAppearance, height: androidx.compose.ui.unit.Dp, completed: Boolean, level: Int = 1) {
    var motion by remember { mutableStateOf(CharacterMotion.Idle) }
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(14.dp))
        .background(characterBackdrop())) {
        val density = LocalDensity.current
        val shortLabel = maxWidth < 340.dp || density.fontScale > 1.15f
        val activeMotion = if (completed) CharacterMotion.Celebrate else motion
        CharacterScene(
            appearance,
            Modifier.fillMaxSize().padding(bottom = 52.dp),
            motion = activeMotion,
            interactive = !completed,
            onInteractiveEmote = { next -> motion = next }
        )
        Column(Modifier.align(Alignment.TopStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Eyebrow(if (shortLabel) { if (completed) "READY" else "LIVE" }
                else { if (completed) "READY TO MOVE" else "LIVE PREVIEW" })
            Text(level.toString().padStart(2, '0'), fontFamily = FontFamily.Monospace, fontSize = 20.sp, fontWeight = FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface)
            Text("LEVEL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            if (completed) "CELEBRATE" else "TAP · ${activeMotion.label.uppercase()}",
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
        )
        Row(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CharacterMotion.entries.forEach { option ->
                val selected = activeMotion == option
                TextButton(
                    onClick = { motion = option },
                    modifier = Modifier.heightIn(min = 42.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
                        )
                        .border(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                            CircleShape
                        ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (selected) "• ${option.label}" else option.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeCard(appearance: CharacterAppearance, selected: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.clip(RoundedCornerShape(12.dp))
        .background(characterBackdrop())
        .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, RoundedCornerShape(12.dp))
        .selectable(selected, onClick = onSelect, role = Role.RadioButton)
        .padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            val scale = with(density) {
                minOf(maxHeight.toPx() / CharacterPixelHeight, maxWidth.toPx() / CharacterPixelWidth).toInt().coerceAtLeast(1)
            }
            CharacterPreview(appearance, pixelsPerUnit = scale)
        }
        Spacer(Modifier.height(6.dp))
        Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally) {
            Text(appearance.type.label, fontWeight = FontWeight.SemiBold,color=colors.onSurface)
            Text(if(selected)"Selected" else "Choose",style=MaterialTheme.typography.labelSmall,
                color=if(selected)colors.primary else colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun characterBackdrop(): Color = MaterialTheme.colorScheme.surfaceContainerLow

@Composable
private fun HairCard(appearance: CharacterAppearance, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.width(112.dp).clip(RoundedCornerShape(10.dp))
        .background(characterBackdrop())
        .border(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant, RoundedCornerShape(10.dp))
        .selectable(selected, onClick = onSelect, role = Role.RadioButton)
        .semantics { contentDescription = "${appearance.hair.label} hairstyle" }
        .padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Show the actual editable character, using the same renderer as the stage.
        val scale = with(LocalDensity.current) { (100.dp.toPx() / CharacterPixelHeight).toInt().coerceAtLeast(1) }
        CharacterPreview(appearance, pixelsPerUnit = scale)
        Text(appearance.hair.label, style = MaterialTheme.typography.labelMedium,color=colors.onSurface)
        Text(if (selected) "SELECTED" else "FREE", style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.primary else colors.onSurfaceVariant)
    }
}

@Composable
private fun Eyebrow(text: String) {
    Text(text, fontFamily = FontFamily.Monospace, fontSize = 10.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
}

@Composable
private fun StarterOutfitCard(appearance: CharacterAppearance, outfit: StarterOutfit, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scale = with(density) { (108.dp.toPx() / CharacterPixelHeight).toInt().coerceAtLeast(1) }
    Column(Modifier.width(104.dp).clip(RoundedCornerShape(10.dp))
        .background(characterBackdrop())
        .border(if (selected) 2.dp else 1.dp, if (selected) colors.onSurface else colors.outlineVariant, RoundedCornerShape(10.dp))
        .selectable(selected, onClick = onSelect, role = Role.RadioButton)
        .semantics { contentDescription = "${outfit.label} outfit, free" }
        .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CharacterPreview(appearance, pixelsPerUnit = scale)
        Text(if (selected) "${outfit.label} ✓" else outfit.label, style = MaterialTheme.typography.labelLarge)
        Text("FREE", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun SectionLabel(title: String, description: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(title: String, choices: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
            choices.forEachIndexed { index, label ->
                FilterChip(selected = selected == index, onClick = { onSelect(index) },
                    modifier = Modifier.heightIn(min = 48.dp), label = { Text(if (selected == index) "$label ✓" else label) })
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Palette(title: String, choices: List<Pair<String, Color>>, selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(choices[selected].first, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEachIndexed { index, (label, color) ->
                Box(Modifier.size(48.dp).clip(CircleShape)
                    .border(if (selected == index) 2.dp else 1.dp,
                        if (selected == index) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .selectable(selected == index, onClick = { onSelect(index) }, role = Role.RadioButton)
                    .semantics { contentDescription = "$title: $label" }.padding(5.dp)
                    .clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                    if (selected == index) Text("✓", color = if (color.luminance() > .4f) Color.Black else Color.White,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))
    }
}
