package com.example.tamo

import com.example.tamo.ui.*
import com.example.tamo.character.*
import kotlin.test.*

class CosmeticShopTest {
    private fun qualified(id:String)=SavedWorkout("Training",600,"",mapOf("Barbell bench press" to List(3){SetRow("40","10",true)}),id,epochMillis(),1200.0,15)
    @Test fun catalogHasUniqueDistinctPiecesAndBothSeasonalCollections(){
        assertEquals(106,CosmeticCatalog.size);assertEquals(106,CosmeticCatalog.map{it.id}.distinct().size)
        assertEquals(CostumeStyle.entries.size-1,CosmeticCatalog.count{it.category=="Costumes"})
        assertEquals(15,CosmeticCatalog.count{it.collection=="Maharlika"})
        assertTrue(CosmeticCatalog.filter{it.collection=="Christmas"}.size>=8);assertTrue(CosmeticCatalog.filter{it.collection=="Halloween"}.size>=8)
        assertTrue(CosmeticCatalog.all{it.price>0&&it.minimumLevel>=1&&it.description.isNotBlank()})
        CharacterType.entries.forEach{type->CosmeticCatalog.forEach{item->val before=CharacterAppearance.starter(type).copy(skin=CharacterTone.Cocoa);val after=item.look(before)
            assertEquals(type,after.type);assertEquals(before.skin,after.skin);assertEquals(before.hair,after.hair);assertEquals(after,CharacterAppearance.fromKeys(after.keys()));assertTrue(item.equipped(after),item.id)
        }}
    }
    @Test fun purchasesAreAtomicPermanentAndCannotChargeTwice(){
        val s=PrototypeState(false);s.coins=200;val item=CosmeticCatalog.first{it.name=="Signal training tee"};s.wishlist.add(item.id);s.savingFor=item.id
        assertEquals(PurchaseResult.Purchased,s.purchaseCosmetic(item.id));assertEquals(100,s.coins);assertEquals(1,s.purchases.size);assertEquals(listOf(item.id),s.owned.toList());assertFalse(item.id in s.wishlist);assertEquals("",s.savingFor)
        assertEquals(PurchaseResult.AlreadyOwned,s.purchaseCosmetic(item.id));assertEquals(100,s.coins);assertEquals(1,s.purchases.size)
        assertTrue(s.equipCosmetic(item.id));assertEquals(ShopTop.SignalTee,s.appearance.shopTop);assertEquals(100,s.coins)
    }
    @Test fun failedPurchasesNeverSpendCoinsOrGrantOwnership(){
        val s=PrototypeState(false);s.coins=10
        assertEquals(PurchaseResult.UnknownItem,s.purchaseCosmetic("missing"));assertEquals(PurchaseResult.InsufficientCoins,s.purchaseCosmetic("Signal training tee"))
        s.coins=9999;assertEquals(PurchaseResult.LevelLocked,s.purchaseCosmetic("TAMO champion armor"));s.level=20
        assertEquals(PurchaseResult.TrainingLocked,s.purchaseCosmetic("TAMO champion armor"));assertEquals(9999,s.coins);assertTrue(s.owned.isEmpty());assertTrue(s.purchases.isEmpty());assertFalse(s.equipCosmetic("Signal training tee"))
    }
    @Test fun completeCostumesKeepIdentityAndCanMixWithOwnedAccessories(){
        val s=PrototypeState(false);s.coins=10000;s.level=8
        listOf("Santa's training suit","Twilight bat wings","Round brass frames").forEach{assertEquals(PurchaseResult.Purchased,s.purchaseCosmetic(it));assertTrue(s.equipCosmetic(it))}
        assertEquals(CostumeStyle.Santa,s.appearance.costume);assertEquals(BackWear.BatWings,s.appearance.backWear);assertEquals(FaceWear.RoundFrames,s.appearance.faceWear)
        s.appearance=s.appearance.withType(CharacterType.Female);assertTrue(s.equipCosmetic("Santa's training suit"));assertEquals(CharacterType.Female,s.appearance.type)
    }
    @Test fun unownedCosmeticFieldsCannotBeKeptThroughSavedOutfits(){
        val s=PrototypeState(false);val hacked=CharacterAppearance(costume=CostumeStyle.Champion,headwear=Headwear.Crown,aura=CharacterAura.Champion)
        assertEquals(CostumeStyle.None,s.sanitizeOwnedLook(hacked).costume);assertEquals(Headwear.None,s.sanitizeOwnedLook(hacked).headwear)
        s.owned.add("Classic Santa hat");val allowed=s.sanitizeOwnedLook(hacked.copy(headwear=Headwear.Santa));assertEquals(Headwear.Santa,allowed.headwear);assertEquals(CharacterAura.None,allowed.aura)
        s.appearance=hacked;s.savedOutfits.add(hacked);val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(CostumeStyle.None,restored.appearance.costume);assertEquals(CharacterAura.None,restored.savedOutfits.single().aura)
    }
    @Test fun ownershipWishlistPurchasesAndPaidOutfitsSurviveRestart(){
        val s=PrototypeState(false);s.coins=1000;s.level=5;assertEquals(PurchaseResult.Purchased,s.purchaseCosmetic("Santa's training suit"));s.equipCosmetic("Santa's training suit");s.savedOutfits.add(s.appearance)
        s.wishlist.add("Starlight orbit");s.savingFor="Starlight orbit"
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));assertEquals(s.coins,restored.coins);assertEquals(s.owned.toList(),restored.owned.toList());assertEquals(s.purchases.toList(),restored.purchases.toList());assertEquals(s.appearance,restored.appearance);assertEquals(s.savedOutfits.toList(),restored.savedOutfits.toList());assertEquals(s.wishlist.toList(),restored.wishlist.toList());assertEquals(s.savingFor,restored.savingFor)
    }
    @Test fun dailyBonusIsSharedAcrossActivitiesAndWorkoutsAndCannotBeReclaimed(){
        val s=PrototypeState(false);s.savedWorkouts.add(qualified("workout"));s.grantTrainingBonuses("workout");assertEquals(20,s.coins)
        s.savedActivities.add(SavedActivity("walk","Walking",600,null,"",epochMillis()));s.grantTrainingBonuses("walk");assertEquals(20,s.coins)
        val restored=PrototypeState(false);assertTrue(restored.restoreText(s.savedText()));restored.grantTrainingBonuses("walk");assertEquals(20,restored.coins);assertEquals(1,restored.coinBonuses.size)
    }
    @Test fun milestonesCannotBeFarmedByDeletingAndAddingRecords(){
        val s=PrototypeState(false);repeat(3){s.savedWorkouts.add(qualified("$it"))};s.grantTrainingBonuses("2");assertEquals(70,s.coins)
        s.grantTrainingBonuses("2");assertEquals(70,s.coins);s.savedWorkouts.removeAt(0);s.savedWorkouts.add(qualified("replacement"));s.grantTrainingBonuses("replacement");assertEquals(70,s.coins)
        val before=s.coins;val w=s.savedWorkouts.first();assertTrue(s.updateWorkout(w.id,w.title,650,"Correction",w.timestamp,w.sets));assertEquals(before,s.coins)
    }
    @Test fun starterClothesRemainFreeAndRemoveOnlyClothingShopLayers(){
        val a=CharacterAppearance(costume=CostumeStyle.Witch,shopTop=ShopTop.Denim,headwear=Headwear.CatEars,backWear=BackWear.Cape)
        val free=a.withOutfit(StarterOutfit.Default);assertEquals(CostumeStyle.None,free.costume);assertEquals(ShopTop.None,free.shopTop);assertEquals(Headwear.CatEars,free.headwear);assertEquals(BackWear.Cape,free.backWear);assertTrue(free.isWearing(StarterOutfit.Default))
        assertEquals(CharacterAppearance(),CharacterAppearance.fromKeys(CharacterAppearance().keys().take(11)))
    }
    @Test fun eligibleSaveAwardsDailyCoinsOnceThroughTheRealSavePath(){
        val noonTs = localTimestamp(localDay(), "12:00")!!
        val s=PrototypeState(false, wallNow = { noonTs })
        assertTrue(s.saveActivity("Walking",600,timestamp=noonTs,fromTimer=false,entryId="walk"));assertEquals(22,s.coins);assertEquals(35,s.xp)
        assertTrue(s.saveActivity("Yoga",600,timestamp=noonTs,fromTimer=false,entryId="yoga"));assertEquals(24,s.coins)
        assertFalse(s.saveActivity("Yoga",600,timestamp=noonTs,fromTimer=false,entryId="yoga"));assertEquals(24,s.coins)
        assertTrue(s.saveActivity("Cycling",600,timestamp=noonTs,fromTimer=false,entryId="ride"));assertEquals(76,s.coins);assertEquals(1,s.level);assertEquals(2,s.coinBonuses.size)
        s.earn(500 - s.xp);assertEquals(2,s.level);assertEquals(176,s.coins)
    }
    @Test fun individualPiecesCanBeRemovedWithoutLosingOtherSlotsOrOwnership(){
        val s=PrototypeState(false);s.coins=2000;s.level=8
        listOf("Classic Santa hat","Midnight varsity jacket").forEach{assertEquals(PurchaseResult.Purchased,s.purchaseCosmetic(it));assertTrue(s.equipCosmetic(it))}
        val balance=s.coins;assertTrue(s.unequipCosmetic("Classic Santa hat"));assertEquals(Headwear.None,s.appearance.headwear);assertEquals(ShopTop.Varsity,s.appearance.shopTop)
        assertEquals(balance,s.coins);assertEquals(2,s.owned.size);assertFalse(s.unequipCosmetic("Classic Santa hat"));assertTrue(s.equipCosmetic("Classic Santa hat"));assertEquals(balance,s.coins)
    }
}
