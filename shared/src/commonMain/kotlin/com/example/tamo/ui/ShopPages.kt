package com.example.tamo.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.tamo.character.*
import kotlinx.coroutines.launch

@Composable
fun ShopPage(screen: Screen, s: PrototypeState, n: Navigator) {
    when (screen.route) {
        Route.Wardrobe -> TamoOutfitStudio(
            state = s,
            nav = n,
            initialTab = OutfitStudioTab.Wardrobe,
            showEarnNavigationButton = true
        )

        Route.Shop -> TamoOutfitStudio(
            state = s,
            nav = n,
            initialTab = OutfitStudioTab.Shop,
            initialFilterArg = screen.arg,
            showEarnNavigationButton = true
        )

        Route.ShopCollections -> TamoOutfitStudio(
            state = s,
            nav = n,
            initialTab = OutfitStudioTab.Shop,
            initialShopView = ShopBrowseView.Collections,
            showEarnNavigationButton = true
        )

        Route.ShopWishlist -> TamoOutfitStudio(
            state = s,
            nav = n,
            initialTab = OutfitStudioTab.Shop,
            initialShopView = ShopBrowseView.Wishlist,
            showEarnNavigationButton = true
        )

        Route.ShopItem -> {
            val item = findCosmetic(screen.arg)
            if (item == null) {
                Heading("Item unavailable.", "This cosmetic is not in the current collection.")
                Secondary("Back to shop") { n.back() }
                return
            }
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${item.collection.uppercase()} / ${item.rarity.label.uppercase()}", fontFamily = LocalTamoType.current.mono, color = cosmeticRarityColor(item.rarity, isDark), fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
                StatusPill(cosmeticStatusText(item, s), active = item.id in s.owned && item.equipped(s.appearance))
            }
            Heading(
                item.name,
                when {
                    item.collection == "Darkforge" && item.category == "Costumes" -> "Armor set · helm & mantle included"
                    item.collection == "Maharlika" && item.category == "Costumes" -> "Warriors of the Islands · headgear & back gear"
                    else -> item.category
                }
            )

            var type by remember { mutableStateOf(s.appearance.type) }
            var compare by remember { mutableStateOf("Try-on") }
            val hasHeadgear = item.category == "Costumes" && item.look(s.appearance).costume.hasToggleableHeadgear()
            var showHelmet by remember(item.id) { mutableStateOf(s.appearance.helmetVisible) }
            val preview = if (compare == "Try-on") item.look(s.appearance.withType(type)).copy(helmetVisible = showHelmet) else s.appearance.withType(type)

            val isDarkStage = item.collection == "Darkforge" || item.collection == "Maharlika" || item.category == "Auras"
            Panel(dark = isDarkStage, accent = isDarkStage) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Avatar(preview, 165.dp, interactive = true)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChipPill(if (compare == "Try-on") "Previewing item" else "My current look", compare == "Try-on") {
                        compare = if (compare == "Try-on") "Current look" else "Try-on"
                    }
                    ChipPill("Fit: ${type.label}", false) {
                        val entries = CharacterType.entries
                        type = entries[(entries.indexOf(type) + 1) % entries.size]
                    }
                    if (hasHeadgear) {
                        val isPlate = item.look(s.appearance).costume.isArmor()
                        ChipPill(
                            if (showHelmet) (if (isPlate) "Helm on" else "Headgear on")
                            else (if (isPlate) "Face visible" else "Headgear off"),
                            showHelmet
                        ) {
                            showHelmet = !showHelmet
                            if (item.id in s.owned && item.equipped(s.appearance)) s.appearance = s.appearance.copy(helmetVisible = showHelmet)
                        }
                    }
                }
            }

            val owned = item.id in s.owned
            val count = s.trainingSessionCount()
            val levelLocked = s.level < item.minimumLevel
            val trainingLocked = count < item.requiredSessions

            if (!owned) Text("${item.price} coins · You have ${s.coins}", fontWeight = FontWeight.SemiBold)

            if (owned) {
                if(!item.equipped(s.appearance))Primary("Equip item", signal = true) {
                    if (s.equipCosmetic(item.id)) {
                        if (hasHeadgear) s.appearance = s.appearance.copy(helmetVisible = showHelmet)
                        n.notify("${item.name} equipped")
                    }
                }
                if (item.equipped(s.appearance)) {
                    Secondary("Unequip this item") {
                        if (s.unequipCosmetic(item.id)) {
                            compare = "Current look"
                            n.notify("Item removed · still owned")
                        }
                    }
                }
            } else {
                val eligible = !levelLocked && !trainingLocked
                val canBuy = eligible && s.coins >= item.price
                Primary(
                    when {
                        levelLocked -> "Unlocks at Level ${item.minimumLevel} (You: ${s.level})"
                        trainingLocked -> "Requires ${item.requiredSessions} sessions (${count}/${item.requiredSessions})"
                        !canBuy -> "Need ${item.price - s.coins} more coins"
                        else -> "Buy for ${item.price} coins"
                    },
                    enabled = canBuy,
                    signal = canBuy
                ) {
                    n.confirm(
                        "Buy ${item.name}?",
                        "Spend ${item.price} earned coins. Balance after purchase: ${s.coins - item.price}. This unlocks the item permanently for both characters.",
                        "Buy & equip"
                    ) {
                        when (s.purchaseCosmetic(item.id)) {
                            PurchaseResult.Purchased -> {
                                s.equipCosmetic(item.id)
                                if (hasHeadgear) s.appearance = s.appearance.copy(helmetVisible = showHelmet)
                                n.go(Route.ShopUnlock, item.id)
                            }
                            PurchaseResult.AlreadyOwned -> {
                                s.equipCosmetic(item.id)
                                if (hasHeadgear) s.appearance = s.appearance.copy(helmetVisible = showHelmet)
                                n.notify("Owned item equipped")
                            }
                            else -> n.notify("Purchase was not completed. Check your coins and unlock requirements.")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Secondary(if (item.id in s.wishlist) "Remove wishlist" else "Wishlist", Modifier.weight(1f)) {
                        if (item.id in s.wishlist) s.wishlist.remove(item.id) else s.wishlist.add(item.id)
                    }
                    Secondary(if (s.savingFor == item.id) "Clear goal" else "Set as goal", Modifier.weight(1f)) {
                        s.savingFor = if (s.savingFor == item.id) "" else item.id
                        if (s.savingFor.isNotBlank() && item.id !in s.wishlist) s.wishlist.add(item.id)
                        n.notify(if (s.savingFor.isBlank()) "Saving goal cleared" else "Saving goal set")
                    }
                }
                if (!canBuy) {
                    Secondary("How to earn coins") { n.go(Route.ShopEarn) }
                }
            }

            Text(item.description, fontSize = 14.sp, lineHeight = 20.sp)
            if (item.requiredSessions > 0) {
                Panel {
                    Text("${count.coerceAtMost(item.requiredSessions)} / ${item.requiredSessions} qualifying training sessions", fontSize = 12.sp)
                    Progress((count.toFloat() / item.requiredSessions).coerceAtMost(1f))
                }
            }
            Secondary("Browse ${item.collection}") { n.go(Route.Shop, item.collection) }
            Secondary("Open wardrobe") { n.go(Route.Wardrobe) }
        }

        Route.ShopUnlock -> {
            val item = findCosmetic(screen.arg)
            if (item == null || item.id !in s.owned) {
                Heading("Find your next unlock.", "Buy a piece with earned coins to add it to your wardrobe.")
                Primary("Explore the shop") { n.go(Route.Shop) }
            } else {
                Kicker("NEW COSMETIC / ${item.rarity.label}", red = true)
                Heading("Earned. Yours.", item.name)
                Panel(dark = true, accent = true) {
                    Avatar(if (item.equipped(s.appearance)) s.appearance else item.look(s.appearance), 230.dp, motion = CharacterMotion.Celebrate)
                    Kicker("UNLOCKED FOR BOTH CHARACTERS")
                    Text("A permanent piece of your collection.", fontSize = 13.sp, color = LocalContentColor.current.copy(alpha = 0.72f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Panel(Modifier.weight(1f)) { Stat((s.purchases.lastOrNull { it.itemId == item.id }?.price ?: item.price).toString(), "COINS SPENT") }
                    Panel(Modifier.weight(1f)) { Stat(s.coins.toString(), "REMAINING") }
                }
                val collection = CosmeticCatalog.filter { it.collection == item.collection }
                val owned = collection.count { it.id in s.owned }
                Panel {
                    Text("${item.collection} · $owned / ${collection.size} collected", fontWeight = FontWeight.SemiBold)
                    Progress(owned.toFloat() / collection.size)
                }
                Primary("Open my wardrobe", signal = true) { n.go(Route.Wardrobe) }
                Secondary("Keep collecting") { n.go(Route.Shop, item.collection) }
            }
        }

        Route.ShopEarn -> {
            Kicker("HOW COINS WORK", red = true)
            Heading("Earn your next chapter.", "Coins come from your recorded effort. Free starter clothes always stay available.")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Panel(Modifier.weight(1f)) { Stat(s.coins.toString(), "COINS TO SPEND") }
                Panel(Modifier.weight(1f)) { Stat(s.level.toString(), "LEVEL") }
            }
            Panel {
                Kicker("EACH SAVED SESSION")
                Text("5 XP per completed workout set, up to 50 XP. Activities earn 1 XP per full minute, up to 30 XP.", fontSize = 13.sp)
                Text("Session coins = session XP ÷ 5, rounded down. Each level-up also awards 100 coins.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val daily = s.coinBonuses.any { it.id == "day:${localDay()}" }
            Panel(dark = !daily, accent = !daily) {
                Kicker(if (daily) "TODAY'S BONUS COLLECTED" else "DAILY TRAINING BONUS", red = true)
                Stat("+20", "COINS", large = true)
                Text("Once per local day: save a workout lasting at least 5 minutes with 3 valid working sets, or an activity lasting at least 10 minutes.", fontSize = 12.sp)
                Text("No streak penalty. Rest days never take away coins or progress.", fontSize = 11.sp, color = LocalContentColor.current.copy(alpha = 0.7f))
            }
            val count = s.trainingSessionCount()
            Section("Training milestones")
            GroupedPanel {
                TrainingMilestones.forEachIndexed { idx, (target, reward) ->
                    val claimed = s.coinBonuses.any { it.id == "sessions:$target" }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("$target sessions", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(if (claimed) "COLLECTED · +$reward" else "+$reward COINS", fontFamily = LocalTamoType.current.mono, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (claimed) signalInk() else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Progress((count.toFloat() / target).coerceAtMost(1f))
                    }
                    if (idx < TrainingMilestones.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                }
            }
            if (s.coinBonuses.isNotEmpty()) {
                Section("Recent rewards")
                GroupedPanel {
                    val recent = s.coinBonuses.takeLast(5).asReversed()
                    recent.forEachIndexed { idx, bonus ->
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(bonus.title, Modifier.weight(1f), fontSize = 13.5.sp)
                            Text("+${bonus.coins}", fontFamily = LocalTamoType.current.mono, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = signalInk())
                        }
                        if (idx < recent.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Primary("Go to training", Modifier.weight(1f), signal = true) { n.root(Route.Train) }
                Secondary("Record activity", Modifier.weight(1f)) { n.root(Route.Move) }
            }
        }

        Route.Tokens -> {
            Heading("Style is earned here.", "The shop uses coins from saved training and level rewards. Real-money token packs are not offered.")
            Primary("How to earn coins") { n.go(Route.ShopEarn) }
            Secondary("Browse the shop") { n.go(Route.Shop) }
        }

        else -> Unit
    }
}
