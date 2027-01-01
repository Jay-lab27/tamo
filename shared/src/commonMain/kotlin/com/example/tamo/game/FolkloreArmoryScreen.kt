package com.example.tamo.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tamo.ui.*

/**
 * In-game Bukang-Liwayway Armory wrapper delegating directly to the app-wide
 * unified [TamoOutfitStudio] (Wardrobe, Shop, Look Studio) plus the game-specific FX tab.
 */
@Composable
internal fun FolkloreArmoryScreen(
    state: PrototypeState,
    atlas: FolkloreAtlas,
    audio: FolkloreAudioController,
    palette: FolklorePalette,
    nav: Navigator,
    initialSubTab: Int = 0, // 0 WARDROBE, 1 SHOP, 2 LOOK, 3 COMBAT FX
    embedded: Boolean = false,
    onOpenVault: (() -> Unit)? = null
) {
    val meta = state.folkloreMeta
    @Suppress("UNUSED_EXPRESSION") state.folkloreMetaVersion
    val mono = LocalTamoType.current.mono

    val studioInitialTab = when (initialSubTab.coerceIn(0, 3)) {
        1 -> OutfitStudioTab.Shop
        2 -> OutfitStudioTab.Look
        3 -> OutfitStudioTab.Extra
        else -> OutfitStudioTab.Wardrobe
    }

    TamoOutfitStudio(
        state = state,
        nav = nav,
        initialTab = studioInitialTab,
        forceDark = true,
        embedded = embedded,
        showEarnNavigationButton = false,
        extraTabLabel = "FX",
        headerSlot = if (embedded) null else {
            {
                FolkloreTabHeader(
                    title = "Wardrobe & Shop",
                    kicker = "TAMO // APPAREL & ARMORY",
                    palette = palette,
                    trailing = {
                        Row(
                            Modifier
                                .clip(CircleShape)
                                .background(palette.stonePanel)
                                .border(1.dp, palette.engravedBorder, CircleShape)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "${state.coins}c",
                                fontFamily = mono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.ivoryText
                            )
                            Box(Modifier.width(1.dp).height(10.dp).background(palette.engravedBright))
                            Text(
                                "${meta.cosmeticFragments}F",
                                fontFamily = mono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.slateAsh
                            )
                        }
                    }
                )
            }
        },
        extraTabContent = {
            CosmeticLoadoutTabContent(state, atlas, audio, nav)
            if (onOpenVault != null) {
                FolkloreActionButton(
                    "OPEN RELIC VAULT & FRAGMENT FORGE",
                    palette,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    audio.play(SoundCue.ButtonClick)
                    onOpenVault()
                }
            }
        },
        onPlayClick = { audio.play(SoundCue.ButtonClick) },
        onPlayPurchase = { audio.play(SoundCue.CoinPickup) },
        onUnlockChanged = { state.touchFolkloreMeta() }
    )
}
