package com.example.tamo

import com.example.tamo.character.*
import com.example.tamo.ui.*
import kotlin.test.*

class DarkforgeTest {
    @Test fun collectionHasSixDistinctOriginalArmorSetsAndEightMixablePieces(){
        val items=CosmeticCatalog.filter{it.collection=="Darkforge"};assertEquals(14,items.size)
        val sets=items.filter{it.category=="Costumes"};assertEquals(6,sets.size);assertEquals(6,sets.map{it.look(CharacterAppearance()).costume}.distinct().size)
        assertTrue(sets.all{it.look(CharacterAppearance()).costume.isArmor()&&it.description.contains("matching helm")})
        assertEquals(3,items.count{it.category=="Headwear"});assertEquals(3,items.count{it.category=="Back pieces"});assertEquals(2,items.count{it.category=="Auras"})
    }
    @Test fun armorAndHelmetVisibilityRoundTripForBothCharacters(){
        CharacterType.entries.forEach{type->CosmeticCatalog.filter{it.collection=="Darkforge"&&it.category=="Costumes"}.forEach{item->
            val a=item.look(CharacterAppearance.starter(type));assertEquals(type,a.type);assertTrue(a.helmetVisible);val open=a.copy(helmetVisible=false)
            assertEquals(open,CharacterAppearance.fromKeys(open.keys()));assertEquals(a,CharacterAppearance.fromKeys(a.keys()))
            // Keys from versions before helmet visibility retain the matching helm by default.
            assertTrue(CharacterAppearance.fromKeys(a.keys().take(19)).helmetVisible)
        }}
    }
    @Test fun ownedArmorRestoresItsOpenHelmetWithoutChangingTheWallet(){
        val s=PrototypeState(false);s.coins=1000;s.level=3
        assertEquals(PurchaseResult.Purchased,s.purchaseCosmetic("Ashen Warden"));assertTrue(s.equipCosmetic("Ashen Warden"));s.appearance=s.appearance.copy(helmetVisible=false);s.savedOutfits.add(s.appearance)
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(CostumeStyle.AshenWarden,restored.appearance.costume);assertFalse(restored.appearance.helmetVisible);assertFalse(restored.savedOutfits.single().helmetVisible);assertEquals(400,restored.coins)
        assertTrue(restored.unequipCosmetic("Ashen Warden"));assertEquals(400,restored.coins);assertTrue(restored.equipCosmetic("Ashen Warden"));assertTrue(restored.appearance.helmetVisible)
    }
    @Test fun darkforgeEndgameSetsEnforceLevelAndTrainingRequirements(){
        val s=PrototypeState(false);s.coins=10000
        assertEquals(PurchaseResult.LevelLocked,s.purchaseCosmetic("Dawnrelic Sovereign"));s.level=12
        assertEquals(PurchaseResult.TrainingLocked,s.purchaseCosmetic("Dawnrelic Sovereign"));assertEquals(10000,s.coins);assertTrue(s.owned.isEmpty())
        repeat(25){s.savedActivities.add(SavedActivity("$it","Walking",600,null,"",epochMillis()))}
        assertEquals(PurchaseResult.Purchased,s.purchaseCosmetic("Dawnrelic Sovereign"));assertEquals(8000,s.coins)
        assertEquals(PurchaseResult.AlreadyOwned,s.purchaseCosmetic("Dawnrelic Sovereign"));assertEquals(8000,s.coins)
    }
}
