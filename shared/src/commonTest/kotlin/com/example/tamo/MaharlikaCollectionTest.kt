package com.example.tamo

import com.example.tamo.character.*
import com.example.tamo.ui.*
import kotlin.test.*

class MaharlikaCollectionTest {
    @Test
    fun collectionHasSixDistinctRegionalWarriorSetsAndNineMixablePieces() {
        val items = CosmeticCatalog.filter { it.collection == "Maharlika" }
        assertEquals(15, items.size)
        assertEquals(15, items.map { it.id }.distinct().size)

        val sets = items.filter { it.category == "Costumes" }
        assertEquals(6, sets.size)
        assertEquals(6, sets.map { it.look(CharacterAppearance()).costume }.distinct().size)
        assertTrue(sets.all { it.look(CharacterAppearance()).costume.isMaharlika() })
        assertTrue(sets.all { it.look(CharacterAppearance()).costume.hasToggleableHeadgear() })
        assertFalse(sets.any { it.look(CharacterAppearance()).costume.isArmor() })

        assertEquals(3, items.count { it.category == "Headwear" })
        assertEquals(1, items.count { it.category == "Shoes" })
        assertEquals(3, items.count { it.category == "Back pieces" })
        assertEquals(2, items.count { it.category == "Auras" })
    }

    @Test
    fun regionalWarriorSetsPreserveFaceAndToggleableHeadgearForBothBodies() {
        val items = CosmeticCatalog.filter { it.collection == "Maharlika" && it.category == "Costumes" }
        CharacterType.entries.forEach { type ->
            items.forEach { item ->
                val withCrest = item.look(CharacterAppearance.starter(type))
                assertEquals(type, withCrest.type)
                assertTrue(withCrest.helmetVisible)
                assertFalse(withCrest.hasClosedHelm(), "${item.name} must keep the face visible")
                assertTrue(withCrest.allowsEyeBlink(), "${item.name} should preserve eye blinking")

                val noCrest = withCrest.copy(helmetVisible = false)
                assertEquals(noCrest, CharacterAppearance.fromKeys(noCrest.keys()))
                assertEquals(withCrest, CharacterAppearance.fromKeys(withCrest.keys()))
            }
        }
    }

    @Test
    fun maharlikaPurchasesEquipMixAndMatchAndPersistAcrossRestarts() {
        val s = PrototypeState(false)
        s.coins = 5000
        s.level = 10
        repeat(25) { s.savedActivities.add(SavedActivity("m$it", "Walking", 600, null, "", epochMillis())) }

        assertEquals(PurchaseResult.Purchased, s.purchaseCosmetic("Tagalog Maginoo"))
        assertEquals(PurchaseResult.Purchased, s.purchaseCosmetic("Carved kalasag shield"))
        assertEquals(PurchaseResult.Purchased, s.purchaseCosmetic("Woven anahaw sandals"))
        assertEquals(PurchaseResult.Purchased, s.purchaseCosmetic("Lakan Bukang-Liwayway"))

        assertTrue(s.equipCosmetic("Tagalog Maginoo"))
        assertTrue(s.equipCosmetic("Carved kalasag shield"))
        assertEquals(CostumeStyle.TagalogMaginoo, s.appearance.costume)
        assertEquals(BackWear.Kalasag, s.appearance.backWear)

        s.appearance = s.appearance.withType(CharacterType.Female).copy(helmetVisible = false)
        s.savedOutfits.add(s.appearance)

        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(s.savedText()))
        assertEquals(CharacterType.Female, restored.appearance.type)
        assertEquals(CostumeStyle.TagalogMaginoo, restored.appearance.costume)
        assertEquals(BackWear.Kalasag, restored.appearance.backWear)
        assertFalse(restored.appearance.helmetVisible)
        assertEquals(restored.appearance, restored.savedOutfits.single())
    }

    @Test
    fun endgameMaharlikaItemsEnforceLevelAndSessionGates() {
        val s = PrototypeState(false)
        s.coins = 10000
        assertEquals(PurchaseResult.LevelLocked, s.purchaseCosmetic("Lakan Bukang-Liwayway"))
        s.level = 10
        assertEquals(PurchaseResult.TrainingLocked, s.purchaseCosmetic("Lakan Bukang-Liwayway"))
        assertTrue(s.owned.isEmpty())

        repeat(25) { s.savedActivities.add(SavedActivity("a$it", "Running", 600, null, "", epochMillis())) }
        assertEquals(PurchaseResult.Purchased, s.purchaseCosmetic("Lakan Bukang-Liwayway"))
        assertEquals(8050, s.coins)
        assertEquals(PurchaseResult.AlreadyOwned, s.purchaseCosmetic("Lakan Bukang-Liwayway"))
    }
}
