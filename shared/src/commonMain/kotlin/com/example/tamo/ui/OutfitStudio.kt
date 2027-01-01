package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.character.*

enum class OutfitStudioTab(val label: String) {
    Wardrobe("WARDROBE"),
    Shop("SHOP"),
    Look("LOOK"),
    Extra("FX")
}

enum class ShopBrowseView(val label: String) {
    Catalog("ALL"),
    Collections("COLLECTIONS"),
    Wishlist("WISHLIST"),
    EarnCoins("EARN COINS")
}

/** Unified palette derived from TAMO MaterialTheme or pinned OLED dark tokens inside the game. */
internal data class StudioPalette(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val cardRaised: Color,
    val stageWell: Color,
    val border: Color,
    val borderStrong: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val accentInk: Color
)

@Composable
internal fun studioPalette(forceDark: Boolean = false): StudioPalette {
    val cs = MaterialTheme.colorScheme
    val isDark = forceDark || cs.background.luminance() < 0.5f
    return if (forceDark) {
        StudioPalette(
            isDark = true,
            bg = Color.Black,
            card = Color(0xFF101012),
            cardRaised = Color(0xFF1C1C20),
            stageWell = Color.Black,
            border = Color(0xFF242429),
            borderStrong = Color(0xFF3A3A42),
            ink = Color.White,
            inkMuted = Color(0xFFA0A0A0),
            accent = Signal,
            accentInk = Signal
        )
    } else {
        StudioPalette(
            isDark = isDark,
            bg = cs.background,
            card = cs.surfaceContainerLow,
            cardRaised = cs.surfaceContainerHigh,
            stageWell = if (isDark) Color.Black else cs.surfaceContainer,
            border = cs.outlineVariant,
            borderStrong = cs.outline,
            ink = cs.onSurface,
            inkMuted = cs.onSurfaceVariant,
            accent = Signal,
            accentInk = signalInk()
        )
    }
}

private val StudioCardShape = RoundedCornerShape(14.dp)
private val StudioWellShape = RoundedCornerShape(10.dp)

/**
 * Single canonical Wardrobe, Clothes Shop, and Look Customization experience shared
 * across TAMO Main App (Route.Wardrobe, Route.Shop, Route.ShopCollections, Route.ShopWishlist)
 * and Bukang-Liwayway (Game Armory & Profile Armory).
 */
@Composable
fun TamoOutfitStudio(
    state: PrototypeState,
    nav: Navigator,
    initialTab: OutfitStudioTab = OutfitStudioTab.Wardrobe,
    initialShopView: ShopBrowseView = ShopBrowseView.Catalog,
    initialFilterArg: String = "",
    forceDark: Boolean = false,
    embedded: Boolean = false,
    showEarnNavigationButton: Boolean = true,
    extraTabLabel: String? = null,
    extraTabContent: (@Composable ColumnScope.() -> Unit)? = null,
    headerSlot: (@Composable () -> Unit)? = null,
    onPlayClick: () -> Unit = {},
    onPlayPurchase: () -> Unit = {},
    onUnlockChanged: () -> Unit = {}
) {
    val pal = studioPalette(forceDark = forceDark)
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val idleOk = !state.reducedMotion && (!forceDark || !state.gamePerformanceMode)

    val tabs = remember(extraTabLabel) {
        buildList {
            add(OutfitStudioTab.Wardrobe)
            add(OutfitStudioTab.Shop)
            add(OutfitStudioTab.Look)
            if (!extraTabLabel.isNullOrBlank() && extraTabContent != null) {
                add(OutfitStudioTab.Extra)
            }
        }
    }

    var activeTab by remember(initialTab, initialFilterArg, initialShopView) {
        mutableStateOf(
            if (initialTab == OutfitStudioTab.Extra && extraTabContent == null) OutfitStudioTab.Wardrobe else initialTab
        )
    }
    var shopView by remember(initialShopView, initialFilterArg) {
        mutableStateOf(
            when {
                initialFilterArg.equals("Collections", true) -> ShopBrowseView.Collections
                initialFilterArg.equals("Wishlist", true) -> ShopBrowseView.Wishlist
                else -> initialShopView
            }
        )
    }
    var previewCosmeticId by remember(initialTab, initialFilterArg) { mutableStateOf<String?>(null) }
    var compareMode by remember { mutableStateOf("TRY-ON") } // TRY-ON | CURRENT
    var statusNote by remember { mutableStateOf<String?>(null) }
    var confirmFreeFit by remember { mutableStateOf(false) }
    var confirmBuyItem by remember { mutableStateOf<Cosmetic?>(null) }

    val previewItem = previewCosmeticId?.let(::findCosmetic)
    val previewLook = remember(state.appearance, previewItem, compareMode) {
        if (previewItem != null && compareMode == "TRY-ON") previewItem.look(state.appearance) else state.appearance
    }
    val ownedCount = remember(state.owned.size) {
        state.owned.mapNotNull(::findCosmetic).distinctBy { it.id }.size
    }

    val outerModifier = if (embedded) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
            .fillMaxSize()
            .background(pal.bg)
    }

    Column(outerModifier) {
        if (!embedded && headerSlot != null) {
            headerSlot()
        }

        Column(
            if (embedded) Modifier.fillMaxWidth()
            else Modifier
                .weight(1f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Unified compact wallet & owned strip when rendered under App's TopBar (no custom headerSlot)
            if (!embedded && headerSlot == null) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(pal.accent))
                        Text(
                            "TAMO // APPAREL & STUDIO",
                            fontFamily = mono,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp,
                            color = pal.inkMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(pal.card)
                                .border(1.dp, pal.border, CircleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("$ownedCount OWNED", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
                        }
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(pal.accent.copy(alpha = 0.14f))
                                .border(1.dp, pal.accent.copy(alpha = 0.5f), CircleShape)
                                .clickable {
                                    onPlayClick()
                                    if (showEarnNavigationButton) nav.go(Route.ShopEarn)
                                    else activeTab = OutfitStudioTab.Shop
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${state.coins}c", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.accentInk)
                            Text("EARN", fontFamily = mono, fontSize = 8.5.sp, color = pal.accentInk)
                        }
                    }
                }
            }

            // Pinned Interactive Hero Showcase Card
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(StudioCardShape)
                    .background(pal.card)
                    .border(1.dp, if (previewItem != null && compareMode == "TRY-ON") pal.accent else pal.border, StudioCardShape)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier
                        .size(width = 96.dp, height = 112.dp)
                        .clip(StudioWellShape)
                        .background(pal.stageWell)
                        .border(1.dp, pal.border, StudioWellShape),
                    contentAlignment = Alignment.Center
                ) {
                    Avatar(previewLook, 102.dp, idle = idleOk, interactive = true)
                }

                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (previewItem != null && compareMode == "TRY-ON") "TRY-ON // ${previewItem.name.uppercase()}"
                            else "YOUR LOOK // LV ${state.level}",
                            fontFamily = mono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (previewItem != null && compareMode == "TRY-ON") pal.accentInk else pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (previewItem != null) {
                            Text(
                                "CLEAR",
                                fontFamily = mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = pal.ink,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(1.dp, pal.borderStrong, CircleShape)
                                    .clickable {
                                        previewCosmeticId = null
                                        compareMode = "TRY-ON"
                                        onPlayClick()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        "$ownedCount PIECES OWNED · ${state.savedOutfits.size}/10 SAVED",
                        fontFamily = mono,
                        fontSize = 9.sp,
                        color = pal.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    statusNote?.let { note ->
                        Text(note, fontFamily = mono, fontSize = 9.sp, color = pal.accentInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioStagePill("FIT: ${state.appearance.type.label.uppercase()}", pal) {
                            val types = CharacterType.entries
                            val next = types[(types.indexOf(state.appearance.type) + 1) % types.size]
                            state.appearance = state.appearance.withType(next)
                            onPlayClick()
                        }
                        if (previewItem != null) {
                            StudioStagePill(
                                if (compareMode == "TRY-ON") "COMPARE" else "SHOW TRY-ON",
                                pal,
                                highlight = compareMode != "TRY-ON"
                            ) {
                                compareMode = if (compareMode == "TRY-ON") "CURRENT" else "TRY-ON"
                                onPlayClick()
                            }
                        }
                        if (previewLook.costume.hasToggleableHeadgear()) {
                            val isPlate = previewLook.costume.isArmor()
                            StudioStagePill(
                                when {
                                    isPlate && state.appearance.helmetVisible -> "HELM ON"
                                    isPlate -> "HELM OFF"
                                    state.appearance.helmetVisible -> "CREST ON"
                                    else -> "CREST OFF"
                                },
                                pal
                            ) {
                                state.appearance = state.appearance.copy(helmetVisible = !state.appearance.helmetVisible)
                                onPlayClick()
                            }
                        }
                        StudioStagePill("SAVE LOOK", pal, enabled = state.savedOutfits.size < 10) {
                            val sanitized = state.sanitizeOwnedLook(state.appearance)
                            if (sanitized !in state.savedOutfits) {
                                state.savedOutfits.add(sanitized)
                                statusNote = "SAVED LOOK #${state.savedOutfits.size}"
                                nav.notify("Saved outfit #${state.savedOutfits.size}")
                            } else {
                                statusNote = "LOOK ALREADY SAVED"
                            }
                            onPlayClick()
                        }
                        if (activeTab == OutfitStudioTab.Look) {
                            StudioStagePill("RANDOM", pal) {
                                state.appearance = state.appearance.randomized()
                                previewCosmeticId = null
                                onPlayClick()
                            }
                        } else if (state.appearance.costume != CostumeStyle.None ||
                            state.appearance.shopTop != ShopTop.None ||
                            state.appearance.shopBottom != ShopBottom.None ||
                            state.appearance.shopShoes != ShopShoes.None
                        ) {
                            StudioStagePill("FREE FIT", pal) {
                                confirmFreeFit = true
                                onPlayClick()
                            }
                        }
                    }
                }
            }

            if (confirmFreeFit) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(StudioCardShape)
                        .background(pal.card)
                        .border(1.dp, pal.accent, StudioCardShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Switch to free outfit? Owned shop gear stays in Wardrobe.",
                        fontSize = 11.5.sp,
                        color = pal.ink,
                        modifier = Modifier.weight(1f)
                    )
                    StudioActionPill("CANCEL", pal, filled = false) { confirmFreeFit = false }
                    StudioActionPill("USE FREE", pal, filled = true, redAccent = true) {
                        state.appearance = state.appearance.copy(
                            costume = CostumeStyle.None,
                            shopTop = ShopTop.None,
                            shopBottom = ShopBottom.None,
                            shopShoes = ShopShoes.None,
                            headwear = Headwear.None,
                            faceWear = FaceWear.None,
                            backWear = BackWear.None,
                            aura = CharacterAura.None
                        ).withOutfit(StarterOutfit.Default)
                        previewCosmeticId = null
                        confirmFreeFit = false
                        statusNote = "EQUIPPED FREE STARTER FIT"
                        onPlayClick()
                    }
                }
            }

            // Pinned Try-On & Purchase Card directly under Hero Stage (stays visible regardless of catalog scroll!)
            if (previewItem != null && (activeTab == OutfitStudioTab.Shop || activeTab == OutfitStudioTab.Wardrobe)) {
                StudioTryOnPurchaseCard(
                    activeItem = previewItem,
                    state = state,
                    pal = pal,
                    nav = nav,
                    confirming = confirmBuyItem?.id == previewItem.id,
                    onRequestConfirm = { confirmBuyItem = previewItem; onPlayClick() },
                    onCancelConfirm = { confirmBuyItem = null; onPlayClick() },
                    onDoneAction = { note, didPurchase ->
                        confirmBuyItem = null
                        if (didPurchase) onPlayPurchase() else onPlayClick()
                        statusNote = note
                        if (didPurchase) previewCosmeticId = null
                        onUnlockChanged()
                    },
                    onOpenEarn = {
                        confirmBuyItem = null
                        previewCosmeticId = null
                        if (showEarnNavigationButton) nav.go(Route.ShopEarn)
                        else {
                            activeTab = OutfitStudioTab.Shop
                            shopView = ShopBrowseView.EarnCoins
                        }
                        onPlayClick()
                    },
                    onClose = {
                        previewCosmeticId = null
                        confirmBuyItem = null
                        compareMode = "TRY-ON"
                        onPlayClick()
                    },
                    onPlayClick = onPlayClick
                )
            }

            // Unified Segmented Tab Bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(pal.card)
                    .border(1.dp, pal.border, CircleShape)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { tab ->
                    val sel = activeTab == tab
                    val title = if (tab == OutfitStudioTab.Extra) (extraTabLabel ?: tab.label) else tab.label
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .background(if (sel) pal.ink else Color.Transparent)
                            .clickable {
                                activeTab = tab
                                if (tab != OutfitStudioTab.Shop && tab != OutfitStudioTab.Wardrobe) {
                                    previewCosmeticId = null
                                    confirmBuyItem = null
                                }
                                onPlayClick()
                            }
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            title.uppercase(),
                            fontFamily = mono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) pal.bg else pal.inkMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            val bodyModifier = if (embedded) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.weight(1f).verticalScroll(rememberScrollState())
            }
            Column(bodyModifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (activeTab) {
                    OutfitStudioTab.Wardrobe -> StudioWardrobeContent(
                        state = state,
                        pal = pal,
                        nav = nav,
                        onPlayClick = onPlayClick,
                        onOpenShop = {
                            activeTab = OutfitStudioTab.Shop
                            onPlayClick()
                        },
                        onOpenLook = {
                            activeTab = OutfitStudioTab.Look
                            onPlayClick()
                        },
                        onNote = { statusNote = it }
                    )
                    OutfitStudioTab.Shop -> StudioShopContent(
                        state = state,
                        pal = pal,
                        shopView = shopView,
                        onChangeShopView = { shopView = it },
                        initialFilterArg = initialFilterArg,
                        selectedPreviewId = previewCosmeticId,
                        onSelectPreview = { id ->
                            compareMode = "TRY-ON"
                            confirmBuyItem = null
                            previewCosmeticId = if (previewCosmeticId == id) null else id
                            onPlayClick()
                        },
                        onPlayClick = onPlayClick
                    )
                    OutfitStudioTab.Look -> StudioLookContent(
                        state = state,
                        pal = pal,
                        onPlayClick = onPlayClick,
                        onNote = { statusNote = it }
                    )
                    OutfitStudioTab.Extra -> extraTabContent?.invoke(this)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

// ------------------------------------------------------------------ 1. WARDROBE TAB

@Composable
private fun StudioWardrobeContent(
    state: PrototypeState,
    pal: StudioPalette,
    nav: Navigator,
    onPlayClick: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenLook: () -> Unit,
    onNote: (String) -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var cat by remember { mutableStateOf("All") }
    var deleteConfirmIdx by remember { mutableStateOf<Int?>(null) }

    val wardrobeTabs = remember(state.savedOutfits.size) {
        listOf("All", "Saved") + ShopCategories.drop(1)
    }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        wardrobeTabs.forEach { t ->
            val sel = cat == t
            val label = if (t == "Saved") "SAVED (${state.savedOutfits.size})" else t.uppercase()
            StudioFilterChip(label, sel, pal) {
                cat = t
                onPlayClick()
            }
        }
    }

    DotDivider()

    if (cat == "Saved") {
        if (state.savedOutfits.isEmpty()) {
            StudioEmptyCard(
                title = "NO SAVED LOOKS YET",
                detail = "Tap SAVE LOOK in the hero stage above to store up to 10 custom outfits.",
                actionLabel = "OPEN LOOK STUDIO",
                pal = pal,
                onAction = onOpenLook
            )
        } else {
            state.savedOutfits.toList().chunked(2).forEachIndexed { rIdx, pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEachIndexed { cIdx, savedLook ->
                        val idx = rIdx * 2 + cIdx
                        val sanitized = state.sanitizeOwnedLook(savedLook)
                        val active = state.appearance == sanitized
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(StudioCardShape)
                                .background(pal.card)
                                .border(1.dp, if (active) pal.accent else pal.border, StudioCardShape)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(StudioWellShape)
                                    .background(pal.stageWell),
                                contentAlignment = Alignment.Center
                            ) {
                                Avatar(sanitized, 84.dp)
                            }
                            Text("LOOK #${idx + 1}", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudioActionPill(
                                    label = if (active) "ACTIVE" else "EQUIP",
                                    pal = pal,
                                    filled = !active,
                                    redAccent = false,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    state.appearance = sanitized
                                    onNote("EQUIPPED LOOK #${idx + 1}")
                                    onPlayClick()
                                    nav.notify("Saved outfit #${idx + 1} equipped")
                                }
                                StudioActionPill(
                                    label = if (deleteConfirmIdx == idx) "SURE?" else "DEL",
                                    pal = pal,
                                    filled = deleteConfirmIdx == idx,
                                    redAccent = deleteConfirmIdx == idx
                                ) {
                                    if (deleteConfirmIdx == idx) {
                                        if (idx in state.savedOutfits.indices) state.savedOutfits.removeAt(idx)
                                        deleteConfirmIdx = null
                                        onNote("DELETED SAVED LOOK")
                                    } else {
                                        deleteConfirmIdx = idx
                                    }
                                    onPlayClick()
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        return
    }

    val ownedItems = remember(state.owned.size, cat) {
        state.owned.mapNotNull(::findCosmetic).distinctBy { it.id }.filter { cat == "All" || it.category == cat }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("OWNED GEAR // ${ownedItems.size}", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
        Text(
            "OPEN SHOP ->",
            fontFamily = mono,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = pal.accentInk,
            modifier = Modifier.clickable(onClick = onOpenShop).padding(vertical = 4.dp)
        )
    }

    if (ownedItems.isEmpty()) {
        StudioEmptyCard(
            title = "NO OWNED PIECES IN ${cat.uppercase()}",
            detail = "Browse the Shop to try on and unlock Maharlika regalia, Darkforge armor, headwear & costumes with earned coins.",
            actionLabel = "BROWSE SHOP",
            pal = pal,
            onAction = onOpenShop
        )
    } else {
        ownedItems.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { item ->
                    val equipped = item.equipped(state.appearance)
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(StudioCardShape)
                            .background(pal.card)
                            .border(1.dp, if (equipped) pal.accent else pal.border, StudioCardShape)
                            .clickable {
                                if (equipped) {
                                    state.unequipCosmetic(item.id)
                                    onNote("UNEQUIPPED ${item.name.uppercase()}")
                                } else {
                                    state.equipCosmetic(item.id)
                                    onNote("EQUIPPED ${item.name.uppercase()}")
                                }
                                onPlayClick()
                            }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(92.dp)
                                .clip(StudioWellShape)
                                .background(if (item.collection == "Darkforge" || item.collection == "Maharlika" || item.category == "Auras") Color(0xFF0A0A0D) else pal.stageWell),
                            contentAlignment = Alignment.Center
                        ) {
                            Avatar(item.look(state.appearance), 86.dp)
                        }
                        Text(item.name, fontFamily = head, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(item.category.uppercase(), fontFamily = mono, fontSize = 8.5.sp, color = pal.inkMuted)
                            Text(
                                if (equipped) "EQUIPPED" else "EQUIP",
                                fontFamily = mono,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (equipped) pal.accentInk else pal.ink
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    if (cat == "All") {
        HorizontalDivider(color = pal.border)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("FREE STARTER OUTFITS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
            Text(
                "CUSTOMIZE COLORS ->",
                fontFamily = mono,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = pal.accentInk,
                modifier = Modifier.clickable(onClick = onOpenLook).padding(vertical = 2.dp)
            )
        }
        StarterOutfit.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { outfit ->
                    val wearing = state.appearance.isWearing(outfit)
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (wearing) pal.ink else pal.card)
                            .border(1.dp, if (wearing) pal.ink else pal.border, CircleShape)
                            .clickable {
                                state.appearance = state.appearance.withOutfit(outfit)
                                onNote("EQUIPPED ${outfit.label.uppercase()}")
                                onPlayClick()
                                nav.notify("${outfit.label} equipped")
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            outfit.label.uppercase(),
                            fontFamily = mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (wearing) pal.bg else pal.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (wearing) Box(Modifier.size(6.dp).clip(CircleShape).background(pal.accent))
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ------------------------------------------------------------------ PINNED TRY-ON & PURCHASE DRAWER

@Composable
private fun StudioTryOnPurchaseCard(
    activeItem: Cosmetic,
    state: PrototypeState,
    pal: StudioPalette,
    nav: Navigator,
    confirming: Boolean,
    onRequestConfirm: () -> Unit,
    onCancelConfirm: () -> Unit,
    onDoneAction: (note: String, didPurchase: Boolean) -> Unit,
    onOpenEarn: () -> Unit,
    onClose: () -> Unit,
    onPlayClick: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val owned = activeItem.id in state.owned
    val equipped = owned && activeItem.equipped(state.appearance)
    val count = state.trainingSessionCount()
    val lvlOk = state.level >= activeItem.minimumLevel
    val sessOk = count >= activeItem.requiredSessions
    val canBuy = !owned && lvlOk && sessOk && state.coins >= activeItem.price
    val darkStage = activeItem.collection == "Darkforge" || activeItem.collection == "Maharlika" || activeItem.category == "Auras"

    Column(
        Modifier
            .fillMaxWidth()
            .clip(StudioCardShape)
            .background(pal.card)
            .border(1.5.dp, pal.accent, StudioCardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        activeItem.collection.uppercase(),
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (darkStage) pal.accentInk else pal.inkMuted
                    )
                    Text("·", fontFamily = mono, fontSize = 8.5.sp, color = pal.inkMuted)
                    Text(
                        activeItem.rarity.label.uppercase(),
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = cosmeticRarityColor(activeItem.rarity, pal.isDark)
                    )
                }
                Text(activeItem.name, fontFamily = head, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(pal.bg)
                        .border(1.dp, if (canBuy || equipped) pal.accent else pal.border, CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        when {
                            equipped -> "EQUIPPED"
                            owned -> "OWNED"
                            else -> "${activeItem.price}c"
                        },
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canBuy || equipped) pal.accentInk else pal.ink
                    )
                }
                Box(
                    Modifier
                        .clip(CircleShape)
                        .border(1.dp, pal.borderStrong, CircleShape)
                        .clickable(onClick = onClose)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("CLOSE", fontFamily = mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
                }
            }
        }

        Text(activeItem.description, fontSize = 11.5.sp, color = pal.inkMuted, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)

        if (!owned && activeItem.requiredSessions > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "${count.coerceAtMost(activeItem.requiredSessions)} / ${activeItem.requiredSessions} QUALIFYING SESSIONS",
                    fontFamily = mono,
                    fontSize = 8.5.sp,
                    color = if (sessOk) pal.ink else pal.accentInk
                )
                Progress((count.toFloat() / activeItem.requiredSessions).coerceIn(0f, 1f))
            }
        }

        if (confirming) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(StudioWellShape)
                    .background(pal.bg)
                    .border(1.dp, pal.borderStrong, StudioWellShape)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Spend ${activeItem.price} earned coins? Balance after: ${state.coins - activeItem.price}c.",
                    fontFamily = mono,
                    fontSize = 9.5.sp,
                    color = pal.ink
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioActionPill("CANCEL", pal, filled = false, modifier = Modifier.weight(1f), onClick = onCancelConfirm)
                    StudioActionPill(
                        "CONFIRM BUY (${activeItem.price}c)",
                        pal,
                        filled = true,
                        redAccent = true,
                        modifier = Modifier.weight(1f)
                    ) {
                        when (state.purchaseCosmetic(activeItem.id)) {
                            PurchaseResult.Purchased -> {
                                state.equipCosmetic(activeItem.id)
                                nav.notify("Unlocked ${activeItem.name}")
                                onDoneAction("BOUGHT & EQUIPPED ${activeItem.name.uppercase()}", true)
                            }
                            PurchaseResult.AlreadyOwned -> {
                                state.equipCosmetic(activeItem.id)
                                onDoneAction("EQUIPPED ${activeItem.name.uppercase()}", false)
                            }
                            else -> onDoneAction("CHECK LEVEL, SESSIONS OR COINS", false)
                        }
                    }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    equipped -> StudioActionPill("UNEQUIP", pal, filled = false, modifier = Modifier.weight(1f)) {
                        state.unequipCosmetic(activeItem.id)
                        onDoneAction("UNEQUIPPED ${activeItem.name.uppercase()}", false)
                    }
                    owned -> StudioActionPill("EQUIP NOW", pal, filled = true, redAccent = false, modifier = Modifier.weight(1f)) {
                        state.equipCosmetic(activeItem.id)
                        onDoneAction("EQUIPPED ${activeItem.name.uppercase()}", false)
                    }
                    else -> {
                        val buyLabel = when {
                            !lvlOk -> "UNLOCKS AT LV ${activeItem.minimumLevel}"
                            !sessOk -> "NEED ${activeItem.requiredSessions} SESS ($count/${activeItem.requiredSessions})"
                            state.coins < activeItem.price -> "NEED ${activeItem.price - state.coins}c MORE"
                            else -> "BUY & EQUIP · ${activeItem.price}c"
                        }
                        StudioActionPill(
                            buyLabel,
                            pal,
                            filled = canBuy,
                            redAccent = canBuy,
                            enabled = canBuy,
                            modifier = Modifier.weight(1f),
                            onClick = onRequestConfirm
                        )
                    }
                }
                if (!owned) {
                    if (state.coins < activeItem.price) {
                        StudioActionPill("EARN", pal, filled = false, onClick = onOpenEarn)
                    }
                    val inWish = activeItem.id in state.wishlist
                    StudioActionPill(if (inWish) "WISHLISTED" else "WISHLIST", pal, filled = inWish) {
                        if (inWish) state.wishlist.remove(activeItem.id) else state.wishlist.add(activeItem.id)
                        onPlayClick()
                    }
                    val isGoal = state.savingFor == activeItem.id
                    StudioActionPill(if (isGoal) "GOAL ON" else "GOAL", pal, filled = isGoal) {
                        state.savingFor = if (isGoal) "" else activeItem.id
                        if (state.savingFor.isNotBlank() && activeItem.id !in state.wishlist) state.wishlist.add(activeItem.id)
                        onPlayClick()
                        nav.notify(if (state.savingFor.isBlank()) "Saving goal cleared" else "Saving goal set")
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ 2. UNIFIED CLOTHES & COSMETICS SHOP TAB

@Composable
private fun StudioShopContent(
    state: PrototypeState,
    pal: StudioPalette,
    shopView: ShopBrowseView,
    onChangeShopView: (ShopBrowseView) -> Unit,
    initialFilterArg: String,
    selectedPreviewId: String?,
    onSelectPreview: (String) -> Unit,
    onPlayClick: () -> Unit
) {
    var collectionFilter by remember(initialFilterArg) {
        mutableStateOf(initialFilterArg.takeIf { it in ShopCollections } ?: "All")
    }
    var catFilter by remember(initialFilterArg) {
        mutableStateOf(initialFilterArg.takeIf { it in ShopCategories } ?: "All")
    }
    var rarityFilter by remember { mutableStateOf("All") }
    var availabilityFilter by remember { mutableStateOf("All items") }
    var sortMode by remember { mutableStateOf("Featured") }
    var query by remember { mutableStateOf("") }

    val head = LocalTamoType.current.heading
    val mono = LocalTamoType.current.mono

    // Shop Browse Sub-View Strip: ALL | COLLECTIONS | WISHLIST | EARN COINS
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ShopBrowseView.entries.forEach { v ->
            val sel = shopView == v
            val label = when (v) {
                ShopBrowseView.Catalog -> "ALL (${CosmeticCatalog.size})"
                ShopBrowseView.Wishlist -> "WISHLIST (${state.wishlist.size})"
                ShopBrowseView.EarnCoins -> "EARN COINS"
                ShopBrowseView.Collections -> "COLLECTIONS"
            }
            StudioFilterChip(label, sel, pal, redWhenSelected = v == ShopBrowseView.EarnCoins) {
                onChangeShopView(v)
                onPlayClick()
            }
        }
    }

    when (shopView) {
        ShopBrowseView.Collections -> {
            val orderedCollections = remember {
                listOf("Maharlika", "Darkforge") + ShopCollections.filter { it != "Maharlika" && it != "Darkforge" }
            }
            orderedCollections.forEach { col ->
                val colItems = CosmeticCatalog.filter { it.collection == col }
                val rep = colItems.firstOrNull { it.category == "Costumes" } ?: colItems.first()
                val ownedInCol = colItems.count { it.id in state.owned }
                val isFeaturedCol = col == "Maharlika" || col == "Darkforge"
                val isDarkCol = isFeaturedCol || col in listOf("Christmas", "Halloween")
                val duoLooks = remember(col) {
                    when (col) {
                        "Maharlika" -> findCosmetic("Tagalog Maginoo")?.let { m ->
                            findCosmetic("Dreamweaver T'nalak")?.let { f -> m to f }
                        }
                        "Darkforge" -> findCosmetic("Ashen Warden")?.let { m ->
                            findCosmetic("Cathedral Sentinel")?.let { f -> m to f }
                        }
                        else -> null
                    }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(StudioCardShape)
                        .background(pal.card)
                        .border(1.dp, if (isFeaturedCol) pal.accent.copy(alpha = 0.55f) else pal.border, StudioCardShape)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier
                                .size(width = if (duoLooks != null) 114.dp else 86.dp, height = 100.dp)
                                .clip(StudioWellShape)
                                .background(if (isFeaturedCol) Color(0xFF0A0A0D) else pal.stageWell)
                                .border(1.dp, pal.border, StudioWellShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (duoLooks != null) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                                    Avatar(duoLooks.first.look(CharacterAppearance.starter(CharacterType.Male)), 88.dp, modifier = Modifier.weight(1f))
                                    Avatar(duoLooks.second.look(CharacterAppearance.starter(CharacterType.Female)), 88.dp, modifier = Modifier.weight(1f))
                                }
                            } else {
                                Avatar(rep.look(state.appearance), 94.dp)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isDarkCol) Box(Modifier.size(5.dp).clip(CircleShape).background(pal.accent))
                                Text(
                                    when (col) {
                                        "Maharlika" -> "MAHARLIKA · WARRIORS"
                                        "Darkforge" -> "DARKFORGE · IRONWORK"
                                        else -> col.uppercase()
                                    },
                                    fontFamily = mono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDarkCol) pal.accentInk else pal.ink
                                )
                            }
                            Text("$ownedInCol / ${colItems.size} OWNED", fontFamily = mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                            Progress(ownedInCol.toFloat() / colItems.size.coerceAtLeast(1))
                            Text("From ${colItems.minOf { it.price }} coins", fontSize = 11.5.sp, color = pal.inkMuted)
                        }
                    }
                    StudioActionPill("BROWSE ${col.uppercase()}", pal, filled = true, redAccent = isFeaturedCol, modifier = Modifier.fillMaxWidth()) {
                        collectionFilter = col
                        catFilter = "All"
                        onChangeShopView(ShopBrowseView.Catalog)
                        onPlayClick()
                    }
                }
            }
            return
        }

        ShopBrowseView.Wishlist -> {
            val wishItems = state.wishlist.mapNotNull(::findCosmetic)
            if (wishItems.isEmpty()) {
                StudioEmptyCard(
                    title = "WISHLIST IS EMPTY",
                    detail = "Tap any item in the shop and select WISHLIST to track items you want next.",
                    actionLabel = "EXPLORE SHOP",
                    pal = pal
                ) { onChangeShopView(ShopBrowseView.Catalog) }
            } else {
                StudioShopItemGrid(
                    items = wishItems,
                    state = state,
                    pal = pal,
                    selectedPreviewId = selectedPreviewId,
                    gridKey = "wishlist:${wishItems.size}",
                    onSelectPreview = onSelectPreview,
                    showWishlistRemove = true,
                    onRemoveWishlist = { id ->
                        state.wishlist.remove(id)
                        onPlayClick()
                    }
                )
            }
            return
        }

        ShopBrowseView.EarnCoins -> {
            StudioEarnCoinsSection(state = state, pal = pal) {
                onChangeShopView(ShopBrowseView.Catalog)
                onPlayClick()
            }
            return
        }

        ShopBrowseView.Catalog -> Unit
    }

    // Search Field
    Field("Search clothes, armor & sets", query) { query = it }

    // Active Saving Goal Banner
    state.savingFor.takeIf { it.isNotBlank() && it !in state.owned }?.let(::findCosmetic)?.let { goal ->
        Column(
            Modifier
                .fillMaxWidth()
                .clip(StudioCardShape)
                .background(pal.card)
                .border(1.dp, pal.borderStrong, StudioCardShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(5.dp).clip(CircleShape).background(pal.accent))
                    Text("SAVING GOAL", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.accentInk)
                }
                Text("${state.coins} / ${goal.price}c", fontFamily = mono, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            }
            Text(goal.name, fontFamily = head, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = pal.ink)
            Progress((state.coins.toFloat() / goal.price.coerceAtLeast(1)).coerceIn(0f, 1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioActionPill("TRY ON & BUY", pal, filled = true, modifier = Modifier.weight(1f)) {
                    onSelectPreview(goal.id)
                }
                StudioActionPill("CLEAR", pal, filled = false) {
                    state.savingFor = ""
                    onPlayClick()
                }
            }
        }
    }

    // Maharlika & Darkforge Dual-Character Spotlight Banners when unfiltered
    if (catFilter == "All" && collectionFilter == "All" && query.isBlank()) {
        val spotlights = listOf(
            listOf("Maharlika", "WARRIORS OF THE ISLANDS", "MAHARLIKA", "6 regional sets · woven weaves & regalia", "Tagalog Maginoo", "Dreamweaver T'nalak") to Color(0xFFE4B852),
            listOf("Darkforge", "WEATHERED STEEL & CLOAKS", "DARKFORGE", "6 armor sets · iron plate & helms", "Ashen Warden", "Cathedral Sentinel") to Color(0xFFD71921)
        )
        spotlights.forEach { (meta, kickerCol) ->
            val colKey = meta[0]
            val kicker = meta[1]
            val heading = meta[2]
            val subtitle = meta[3]
            val mLook = findCosmetic(meta[4])
            val fLook = findCosmetic(meta[5])
            if (mLook != null && fLook != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(StudioCardShape)
                        .background(if (pal.isDark) pal.card else Color(0xFF101012))
                        .border(1.dp, pal.accent.copy(alpha = 0.6f), StudioCardShape)
                        .clickable {
                            collectionFilter = colKey
                            onPlayClick()
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(kickerCol))
                            Text(kicker, fontFamily = mono, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = kickerCol)
                        }
                        Text(heading, fontFamily = head, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(subtitle, fontSize = 11.5.sp, color = Color(0xFFA0A0A0))
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(pal.accent)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("EXPLORE ->", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Row(Modifier.width(114.dp), horizontalArrangement = Arrangement.spacedBy((-8).dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Avatar(mLook.look(CharacterAppearance.starter(CharacterType.Male)), 92.dp)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Avatar(fLook.look(CharacterAppearance.starter(CharacterType.Female)), 92.dp)
                        }
                    }
                }
            }
        }
    }

    // Collection & Category Horizontal Pill Strips
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (listOf("All", "Maharlika", "Darkforge") + ShopCollections.filter { it != "Maharlika" && it != "Darkforge" }).forEach { col ->
            StudioFilterChip(col.uppercase(), collectionFilter == col, pal, redWhenSelected = true) {
                collectionFilter = col
                onPlayClick()
            }
        }
    }

    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ShopCategories.forEach { cat ->
            StudioFilterChip(cat.uppercase(), catFilter == cat, pal) {
                catFilter = cat
                onPlayClick()
            }
        }
    }

    Disclosure("FILTERS & SORT") {
        Text("RARITY", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
        Chips(listOf("All") + CosmeticRarity.entries.map { it.label }, rarityFilter) { rarityFilter = it }
        Text("AVAILABILITY", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
        Chips(listOf("All items", "Not owned", "Owned", "Affordable"), availabilityFilter) { availabilityFilter = it }
        Text("SORT BY", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
        Chips(listOf("Featured", "Price: low first", "Price: high first", "Level"), sortMode) { sortMode = it }
    }

    val filtered = remember(catFilter, collectionFilter, rarityFilter, availabilityFilter, sortMode, query, state.owned.size, state.coins, state.level) {
        CosmeticCatalog.filter { item ->
            (catFilter == "All" || item.category == catFilter) &&
                (collectionFilter == "All" || item.collection == collectionFilter) &&
                (rarityFilter == "All" || item.rarity.label == rarityFilter) &&
                (query.isBlank() || "${item.name} ${item.collection} ${item.description}".contains(query, true)) &&
                when (availabilityFilter) {
                    "Not owned" -> item.id !in state.owned
                    "Owned" -> item.id in state.owned
                    "Affordable" -> item.id !in state.owned && item.price <= state.coins && state.level >= item.minimumLevel && state.trainingSessionCount() >= item.requiredSessions
                    else -> true
                }
        }.let { list ->
            when (sortMode) {
                "Featured" -> list.sortedWith(
                    compareBy<Cosmetic> {
                        when {
                            it.collection == "Maharlika" && it.category == "Costumes" -> 0
                            it.collection == "Darkforge" && it.category == "Costumes" -> 1
                            it.collection == "Maharlika" -> 2
                            it.category == "Costumes" -> 3
                            else -> 4
                        }
                    }.thenBy { it.minimumLevel }
                )
                "Price: high first" -> list.sortedByDescending { it.price }
                "Level" -> list.sortedBy { it.minimumLevel }
                else -> list.sortedBy { it.price }
            }
        }
    }

    DotDivider()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("TAP ITEM TO TRY ON & BUY", fontFamily = mono, fontSize = 9.sp, color = pal.inkMuted)
        Text("${filtered.size} / ${CosmeticCatalog.size}", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pal.ink)
    }

    StudioShopItemGrid(
        items = filtered,
        state = state,
        pal = pal,
        selectedPreviewId = selectedPreviewId,
        gridKey = "$catFilter|$collectionFilter|$rarityFilter|$availabilityFilter|$sortMode|$query",
        onSelectPreview = onSelectPreview,
        onClearFilters = {
            query = ""
            catFilter = "All"
            collectionFilter = "All"
            rarityFilter = "All"
            availabilityFilter = "All items"
        }
    )

    Text(
        "All pieces stay permanently unlocked, share across both body frames, and never alter combat stats.",
        fontSize = 11.sp,
        color = pal.inkMuted,
        lineHeight = 16.sp
    )
}

@Composable
private fun StudioShopItemGrid(
    items: List<Cosmetic>,
    state: PrototypeState,
    pal: StudioPalette,
    selectedPreviewId: String?,
    gridKey: String,
    onSelectPreview: (String) -> Unit,
    showWishlistRemove: Boolean = false,
    onRemoveWishlist: ((String) -> Unit)? = null,
    onClearFilters: (() -> Unit)? = null
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    var limit by remember(gridKey) { mutableIntStateOf(20) }

    if (items.isEmpty()) {
        StudioEmptyCard(
            title = "NO MATCHING ITEMS",
            detail = "Adjust search keywords or clear filters to browse all ${CosmeticCatalog.size} pieces.",
            actionLabel = if (onClearFilters != null) "CLEAR FILTERS" else "",
            pal = pal,
            onAction = onClearFilters ?: {}
        )
        return
    }

    val visible = items.take(limit)
    visible.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            pair.forEach { item ->
                val owned = item.id in state.owned
                val equipped = owned && item.equipped(state.appearance)
                val tryOn = selectedPreviewId == item.id
                val darkStage = item.collection == "Darkforge" || item.collection == "Maharlika" || item.category == "Auras"
                val readyToBuy = !owned && state.coins >= item.price && state.level >= item.minimumLevel && state.trainingSessionCount() >= item.requiredSessions

                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(StudioCardShape)
                        .background(pal.card)
                        .border(
                            if (tryOn || equipped) 1.5.dp else 1.dp,
                            when {
                                tryOn -> pal.accent
                                equipped -> pal.ink
                                else -> pal.border
                            },
                            StudioCardShape
                        )
                        .clickable { onSelectPreview(item.id) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            item.rarity.label.uppercase(),
                            fontFamily = mono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = cosmeticRarityColor(item.rarity, pal.isDark)
                        )
                        Text(
                            when {
                                equipped -> "ON"
                                owned -> "OWNED"
                                else -> "${item.price}c"
                            },
                            fontFamily = mono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (equipped || readyToBuy) pal.accentInk else pal.ink
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(StudioWellShape)
                            .background(if (darkStage) Color(0xFF0A0A0D) else pal.stageWell),
                        contentAlignment = Alignment.Center
                    ) {
                        Avatar(item.look(state.appearance), 86.dp)
                    }
                    Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.name, fontFamily = head, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = pal.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.collection.uppercase(), fontFamily = mono, fontSize = 8.5.sp, color = pal.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        cosmeticStatusText(item, state).uppercase(),
                        fontFamily = mono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (equipped || readyToBuy) pal.accentInk else pal.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (showWishlistRemove && onRemoveWishlist != null) {
                        StudioActionPill("REMOVE", pal, filled = false, modifier = Modifier.fillMaxWidth()) {
                            onRemoveWishlist(item.id)
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }

    if (items.size > visible.size) {
        StudioActionPill(
            label = "SHOW MORE (${items.size - visible.size} REMAINING)",
            pal = pal,
            filled = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            limit += 24
        }
    }
}

// ------------------------------------------------------------------ 3. LOOK CUSTOMIZATION TAB

@Composable
private fun StudioLookContent(
    state: PrototypeState,
    pal: StudioPalette,
    onPlayClick: () -> Unit,
    onNote: (String) -> Unit
) {
    val mono = LocalTamoType.current.mono
    val app = state.appearance

    DotDivider()

    // Body Frame
    Text("BODY FRAME", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(pal.card)
            .border(1.dp, pal.border, CircleShape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CharacterType.entries.forEach { ct ->
            val sel = app.type == ct
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(CircleShape)
                    .background(if (sel) pal.ink else Color.Transparent)
                    .clickable {
                        state.appearance = app.withType(ct)
                        onNote("FRAME: ${ct.label.uppercase()}")
                        onPlayClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(ct.label.uppercase(), fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) pal.bg else pal.inkMuted)
            }
        }
    }

    HorizontalDivider(color = pal.border)

    // Skin Tone swatches
    Text("SKIN TONE", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CharacterTone.entries.forEach { tone ->
            StudioSwatchChip(tone.label, tone.color, app.skin == tone, pal) {
                state.appearance = app.copy(skin = tone)
                onPlayClick()
            }
        }
    }

    HorizontalDivider(color = pal.border)

    // Hair Style
    Text("HAIRSTYLE (${app.type.label.uppercase()})", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    val availableHair = remember(app.type) { HairStyle.availableFor(app.type) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        availableHair.forEach { hs ->
            StudioFilterChip(hs.label.uppercase(), app.hair == hs, pal) {
                state.appearance = app.copy(hair = hs)
                onPlayClick()
            }
        }
    }

    // Hair Color
    Text("HAIR COLOR", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HairColor.entries.forEach { hc ->
            StudioSwatchChip(hc.label, hc.color, app.hairColor == hc, pal) {
                state.appearance = app.copy(hairColor = hc)
                onPlayClick()
            }
        }
    }

    HorizontalDivider(color = pal.border)

    // Eye Color & Free Accessory
    Text("EYE COLOR", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EyeColor.entries.forEach { ec ->
            StudioSwatchChip(ec.label, ec.color, app.eyes == ec, pal) {
                state.appearance = app.copy(eyes = ec)
                onPlayClick()
            }
        }
    }

    Text("FACE ACCESSORY", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CharacterAccessory.entries.forEach { acc ->
            StudioFilterChip(acc.label.uppercase(), app.accessory == acc && app.faceWear == FaceWear.None, pal) {
                state.appearance = app.copy(accessory = acc, faceWear = FaceWear.None)
                onPlayClick()
            }
        }
    }

    HorizontalDivider(color = pal.border)

    // Free Starter Outfit Style & Colors
    Text("FREE CLOTHING STYLE & COLORS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
    if (app.costume != CostumeStyle.None || app.shopTop != ShopTop.None || app.shopBottom != ShopBottom.None || app.shopShoes != ShopShoes.None) {
        Text(
            "Editing a free clothing style switches off active shop clothes (items stay owned in Wardrobe).",
            fontSize = 11.sp,
            color = pal.inkMuted
        )
    }

    Text("TOP STYLE", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TopStyle.entries.forEach { ts ->
            val sel = app.costume == CostumeStyle.None && app.shopTop == ShopTop.None && app.top == ts
            StudioFilterChip(ts.labelFor(app.type).uppercase(), sel, pal) {
                state.appearance = app.copy(top = ts, costume = CostumeStyle.None, shopTop = ShopTop.None)
                onNote("TOP: ${ts.labelFor(app.type).uppercase()}")
                onPlayClick()
            }
        }
    }

    Text("TOP COLOR", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutfitColor.entries.forEach { oc ->
            val sel = app.costume == CostumeStyle.None && app.shopTop == ShopTop.None && app.topColor == oc
            StudioSwatchChip(oc.label, oc.color, sel, pal) {
                state.appearance = app.copy(topColor = oc, costume = CostumeStyle.None, shopTop = ShopTop.None)
                onPlayClick()
            }
        }
    }

    Text("BOTTOM STYLE", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        BottomStyle.entries.forEach { bs ->
            val sel = app.costume == CostumeStyle.None && app.shopBottom == ShopBottom.None && app.bottom == bs
            StudioFilterChip(bs.labelFor(app.type).uppercase(), sel, pal) {
                state.appearance = app.copy(bottom = bs, costume = CostumeStyle.None, shopBottom = ShopBottom.None)
                onNote("BOTTOM: ${bs.labelFor(app.type).uppercase()}")
                onPlayClick()
            }
        }
    }

    Text("BOTTOM COLOR", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutfitColor.entries.forEach { oc ->
            val sel = app.costume == CostumeStyle.None && app.shopBottom == ShopBottom.None && app.bottomColor == oc
            StudioSwatchChip(oc.label, oc.color, sel, pal) {
                state.appearance = app.copy(bottomColor = oc, costume = CostumeStyle.None, shopBottom = ShopBottom.None)
                onPlayClick()
            }
        }
    }

    Text("SHOE COLOR", fontFamily = mono, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = pal.inkMuted)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutfitColor.entries.forEach { oc ->
            val sel = app.costume == CostumeStyle.None && app.shopShoes == ShopShoes.None && app.shoeColor == oc
            StudioSwatchChip(oc.label, oc.color, sel, pal) {
                state.appearance = app.copy(shoeColor = oc, costume = CostumeStyle.None, shopShoes = ShopShoes.None)
                onPlayClick()
            }
        }
    }
}

// ------------------------------------------------------------------ Shared Earn Coins Panel

@Composable
internal fun StudioEarnCoinsSection(
    state: PrototypeState,
    pal: StudioPalette,
    onBackToCatalog: () -> Unit
) {
    val mono = LocalTamoType.current.mono
    val head = LocalTamoType.current.heading
    val daily = state.coinBonuses.any { it.id == "day:${localDay()}" }
    val count = state.trainingSessionCount()

    Column(
        Modifier
            .fillMaxWidth()
            .clip(StudioCardShape)
            .background(pal.card)
            .border(1.dp, if (!daily) pal.accent else pal.border, StudioCardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(pal.accent))
                Text(if (daily) "TODAY'S BONUS COLLECTED" else "DAILY TRAINING BONUS", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.accentInk)
            }
            DotValue("+20c", fontSize = 20.sp, color = pal.ink)
        }
        Text(
            "Save a workout lasting at least 5 minutes with 3 valid sets, or record an activity of 10+ minutes. Every level-up awards +100 coins.",
            fontSize = 12.sp,
            color = pal.inkMuted,
            lineHeight = 17.sp
        )
        Text(
            "Play Bukang-Liwayway hunts & complete achievements for bonus coin & fragment rewards too.",
            fontSize = 11.5.sp,
            color = pal.inkMuted
        )
    }

    Text("TRAINING MILESTONES ($count SESSIONS)", fontFamily = mono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(StudioCardShape)
            .background(pal.card)
            .border(1.dp, pal.border, StudioCardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TrainingMilestones.forEachIndexed { idx, (target, reward) ->
            val claimed = state.coinBonuses.any { it.id == "sessions:$target" }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("$target sessions", fontFamily = head, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
                    Text(
                        if (claimed) "COLLECTED · +$reward" else "+$reward COINS",
                        fontFamily = mono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (claimed) pal.accentInk else pal.inkMuted
                    )
                }
                Progress((count.toFloat() / target).coerceIn(0f, 1f))
            }
            if (idx < TrainingMilestones.lastIndex) HorizontalDivider(color = pal.border)
        }
    }

    StudioActionPill("BACK TO CATALOG", pal, filled = true, modifier = Modifier.fillMaxWidth(), onClick = onBackToCatalog)
}

// ------------------------------------------------------------------ Unified Primitives

@Composable
private fun StudioStagePill(
    label: String,
    pal: StudioPalette,
    enabled: Boolean = true,
    highlight: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(if (highlight) pal.ink else pal.bg)
            .border(1.dp, if (highlight) pal.ink else pal.border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            label,
            fontFamily = LocalTamoType.current.mono,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = when {
                highlight -> pal.bg
                enabled -> pal.ink
                else -> pal.inkMuted.copy(alpha = 0.55f)
            },
            maxLines = 1
        )
    }
}

@Composable
private fun StudioFilterChip(
    label: String,
    selected: Boolean,
    pal: StudioPalette,
    redWhenSelected: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        selected && redWhenSelected -> pal.accent
        selected -> pal.ink
        else -> pal.card
    }
    val fg = when {
        selected && redWhenSelected -> Color.White
        selected -> pal.bg
        else -> pal.inkMuted
    }
    val bd = when {
        selected && redWhenSelected -> pal.accent
        selected -> pal.ink
        else -> pal.border
    }
    Box(
        Modifier
            .heightIn(min = 34.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, bd, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = LocalTamoType.current.mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StudioSwatchChip(
    label: String,
    swatch: Color,
    selected: Boolean,
    pal: StudioPalette,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(if (selected) pal.ink else pal.card)
            .border(1.dp, if (selected) pal.ink else pal.border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(swatch).border(1.dp, pal.borderStrong, CircleShape))
        Text(
            label.uppercase(),
            fontFamily = LocalTamoType.current.mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) pal.bg else pal.ink,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioActionPill(
    label: String,
    pal: StudioPalette,
    filled: Boolean,
    redAccent: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> pal.cardRaised
        filled && redAccent -> pal.accent
        filled -> pal.ink
        else -> pal.bg
    }
    val fg = when {
        !enabled -> pal.inkMuted
        filled && redAccent -> Color.White
        filled -> pal.bg
        else -> pal.ink
    }
    val bd = when {
        !enabled -> pal.border
        filled && redAccent -> pal.accent
        filled -> pal.ink
        else -> pal.borderStrong
    }
    Box(
        modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, bd, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontFamily = LocalTamoType.current.mono,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudioEmptyCard(
    title: String,
    detail: String,
    actionLabel: String = "",
    pal: StudioPalette,
    onAction: () -> Unit = {}
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(StudioCardShape)
            .background(pal.card)
            .border(1.dp, pal.border, StudioCardShape)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = pal.ink)
        Text(detail, fontSize = 12.sp, color = pal.inkMuted, textAlign = TextAlign.Center, lineHeight = 17.sp)
        if (actionLabel.isNotBlank()) {
            StudioActionPill(actionLabel, pal, filled = true, redAccent = true, modifier = Modifier.fillMaxWidth(), onClick = onAction)
        }
    }
}

internal fun cosmeticStatusText(item: Cosmetic, s: PrototypeState): String = when {
    item.id in s.owned && item.equipped(s.appearance) -> "Equipped"
    item.id in s.owned -> "Owned"
    s.level < item.minimumLevel -> "Locked · Lv ${item.minimumLevel}"
    s.trainingSessionCount() < item.requiredSessions -> "Locked · ${item.requiredSessions} sess"
    s.coins < item.price -> "Need ${item.price - s.coins}c"
    else -> "Ready to buy"
}

internal fun cosmeticRarityColor(rarity: CosmeticRarity, isDark: Boolean): Color = when (rarity) {
    CosmeticRarity.Legendary -> if (isDark) Color(0xFFFF6668) else Color(0xFFA31016)
    CosmeticRarity.Epic -> if (isDark) Color(0xFFE59F3C) else Color(0xFF8C5200)
    CosmeticRarity.Rare -> if (isDark) Color.White else Color(0xFF0E0E10)
    CosmeticRarity.Everyday -> if (isDark) Color(0xFFA0A0A0) else Color(0xFF56565C)
}
