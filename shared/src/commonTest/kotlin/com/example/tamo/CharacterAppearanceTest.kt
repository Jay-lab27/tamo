package com.example.tamo

import com.example.tamo.character.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNotEquals

class CharacterAppearanceTest {
    @Test
    fun newHaircutsStayAvailableAndRoundTripForTheirCharacterType() {
        val additions = mapOf(
            CharacterType.Male to listOf(HairStyle.Buzz, HairStyle.Quiff, HairStyle.Mohawk, HairStyle.CurlyTop, HairStyle.TopKnot, HairStyle.Curtains),
            CharacterType.Female to listOf(HairStyle.SpaceBuns, HairStyle.TwinBraids, HairStyle.WavyLob, HairStyle.HighPuff, HairStyle.SideBraid),
        )
        for ((type, styles) in additions) for (hair in styles) {
            assertTrue(hair in HairStyle.availableFor(type))
            val other = if (type == CharacterType.Male) CharacterType.Female else CharacterType.Male
            assertTrue(hair !in HairStyle.availableFor(other))
            val look = CharacterAppearance.starter(type).copy(hair = hair, hairColor = HairColor.Auburn)
            assertEquals(look, CharacterAppearance.fromKeys(look.keys()))
            assertTrue(look.withType(other).hair in HairStyle.availableFor(other))
        }
    }

    @Test
    fun customFemaleOutfitSurvivesStateRestoration() {
        val appearance = CharacterAppearance(
            type = CharacterType.Female, skin = CharacterTone.Cocoa, hair = HairStyle.Ponytail,
            hairColor = HairColor.Silver, top = TopStyle.Hoodie, topColor = OutfitColor.Red,
            bottom = BottomStyle.Shorts, bottomColor = OutfitColor.Slate,
            shoeColor = OutfitColor.Chalk, eyes = EyeColor.Hazel, accessory = CharacterAccessory.Glasses,
        )
        assertEquals(appearance, CharacterAppearance.fromKeys(appearance.keys()))
    }

    @Test
    fun randomizePreservesChosenCharacterType() {
        val random = Random(42)
        CharacterType.entries.forEach { type ->
            var appearance = CharacterAppearance.starter(type)
            repeat(100) {
                appearance = appearance.randomized(random)
                assertEquals(type, appearance.type)
                assertTrue(appearance.hair in HairStyle.availableFor(type))
                assertEquals(appearance, CharacterAppearance.fromKeys(appearance.keys()))
            }
        }
    }

    @Test
    fun unavailableRestoredChoiceUsesSafeStarter() {
        val keys = CharacterAppearance.starter(CharacterType.Female).keys().toMutableList()
        keys[2] = "RemovedHairstyle"
        assertEquals(CharacterAppearance(), CharacterAppearance.fromKeys(keys))
        assertEquals(CharacterAppearance(), CharacterAppearance.fromKeys(emptyList()))
    }

    @Test
    fun olderSavedOutfitRestoresWithoutResettingItsAppearance() {
        val saved = CharacterAppearance(
            type = CharacterType.Female, skin = CharacterTone.Umber, hair = HairStyle.Bob,
            top = TopStyle.Hoodie, topColor = OutfitColor.Red,
        )
        assertEquals(saved, CharacterAppearance.fromKeys(saved.keys().take(10)))
    }

    @Test
    fun bothCharactersStartWithTheSameFreeDefaultClothing() {
        val male = CharacterAppearance.starter(CharacterType.Male)
        val female = CharacterAppearance.starter(CharacterType.Female)
        assertEquals(male.top, female.top)
        assertEquals(male.topColor, female.topColor)
        assertEquals(male.bottom, female.bottom)
        assertEquals(male.bottomColor, female.bottomColor)
        assertEquals(male.shoeColor, female.shoeColor)
        assertNotEquals(male.hair, female.hair)
        assertTrue(male.isWearing(StarterOutfit.Default))
        assertTrue(female.isWearing(StarterOutfit.Default))
    }

    @Test
    fun typeSwitchUpdatesHairWithoutDiscardingPersonalization() {
        val male = CharacterAppearance(hair = HairStyle.Swept, skin = CharacterTone.Cocoa,
            hairColor = HairColor.Silver, topColor = OutfitColor.Red, accessory = CharacterAccessory.Glasses)
        val female = male.withType(CharacterType.Female)
        assertTrue(female.hair in HairStyle.availableFor(CharacterType.Female))
        assertEquals(male.skin, female.skin)
        assertEquals(male.hairColor, female.hairColor)
        assertEquals(male.topColor, female.topColor)
        assertEquals(male.accessory, female.accessory)
    }

    @Test
    fun freeOutfitPresetsPreserveAppearanceAndRestoreCorrectly() {
        CharacterType.entries.forEach { type ->
            val before = CharacterAppearance.starter(type).copy(skin = CharacterTone.Clay,
                hairColor = HairColor.Auburn, accessory = CharacterAccessory.Headband)
            StarterOutfit.entries.forEach { outfit ->
                val after = before.withOutfit(outfit)
                assertEquals(before.hair, after.hair)
                assertEquals(before.skin, after.skin)
                assertEquals(before.hairColor, after.hairColor)
                assertEquals(before.accessory, after.accessory)
                assertTrue(after.isWearing(outfit))
                assertEquals(after, CharacterAppearance.fromKeys(after.keys()))
            }
        }
    }

    @Test
    fun sprintSetIsFreeAndClearsShopClothing() {
        for (type in CharacterType.entries) {
            val before = CharacterAppearance.starter(type).copy(costume = CostumeStyle.Santa,
                shopTop = ShopTop.Tech, shopBottom = ShopBottom.Cargo, shopShoes = ShopShoes.Boots,
                headwear = Headwear.Crown)
            val sprint = before.withOutfit(StarterOutfit.Sprint)
            assertEquals(TopStyle.ZipVest, sprint.top)
            assertEquals(BottomStyle.TrackPants, sprint.bottom)
            assertEquals(CostumeStyle.None, sprint.costume)
            assertEquals(ShopTop.None, sprint.shopTop)
            assertEquals(ShopBottom.None, sprint.shopBottom)
            assertEquals(ShopShoes.None, sprint.shopShoes)
            assertEquals(before.headwear, sprint.headwear)
            assertEquals(sprint, CharacterAppearance.fromKeys(sprint.keys()))
        }
    }

    @Test
    fun legacyUnsupportedHairIsReplacedWithoutLosingTheOutfit() {
        val legacy = CharacterAppearance(hair = HairStyle.Long, top = TopStyle.Hoodie,
            topColor = OutfitColor.Oat, accessory = CharacterAccessory.Glasses)
        val restored = CharacterAppearance.fromKeys(legacy.keys())
        assertEquals(HairStyle.Crop, restored.hair)
        assertEquals(legacy.top, restored.top)
        assertEquals(legacy.topColor, restored.topColor)
        assertEquals(legacy.accessory, restored.accessory)
    }
}
