package com.example.tamo

import com.example.tamo.character.*
import com.example.tamo.ui.CosmeticCatalog
import java.io.File
import kotlin.math.*
import kotlin.test.*

class CharacterPipelineTest {
    private fun atlas()=CharacterAtlas.decode(File("src/commonMain/composeResources/files/character.atlas").readBytes())

    @Test fun allHairstylesHaveDistinctTintablePreviewLayers() {
        val atlas=atlas()
        for(type in CharacterType.entries) {
            val previews=HairStyle.availableFor(type).map{hair->
                val look=CharacterAppearance.starter(type).copy(hair=hair)
                val slices=characterSlices(look)
                val hairSlices=slices.filter{characterAtlasKeys.getValue(it.resource).contains("hair")}
                assertTrue(hairSlices.isNotEmpty(),"$type $hair")
                assertTrue(hairSlices.all{
                    val scalp=characterAtlasKeys.getValue(it.resource).endsWith("_scalp")
                    it.tint==if(scalp)look.skin.color else look.hairColor.color
                },"$type $hair tint")
                val hairPixels=atlas.pixels(hairSlices)
                assertTrue(hairPixels.colors.any{it!=0},"$type $hair artwork")
                assertTrue(hairPixels.colors.indices.all{hairPixels.colors[it]==0||hairPixels.attachments[it]==0})
                atlas.pixels(slices).colors
            }
            for(i in previews.indices)for(j in i+1 until previews.size)
                assertFalse(previews[i].contentEquals(previews[j]),"$type preview $i and $j")
        }
    }

    @Test fun newHaircutsRespectCoveredAndClosedHeadwear() {
        val atlas=atlas()
        for(type in CharacterType.entries)for(hair in HairStyle.availableFor(type)) {
            val base=CharacterAppearance.starter(type).copy(hair=hair)
            val hat=base.copy(headwear=Headwear.Cap)
            assertTrue(hat.hasCoveredHair())
            val helmet=base.copy(headwear=Headwear.RustedHelm)
            val hairSlices=characterSlices(helmet).filter{characterAtlasKeys.getValue(it.resource).contains("hair")}
            val pixels=atlas.pixels(hairSlices).colors
            assertTrue((0 until 53*80).all{pixels[it]==0},"$type $hair helmet")
        }
    }

    @Test fun newHairlinesCoverTempleGapsAndRemoveTheOldFringeOutline() {
        val atlas=atlas()
        val skin=0xFFFFC3A1.toInt()
        for(hair in listOf(HairStyle.SpaceBuns,HairStyle.TwinBraids,HairStyle.WavyLob)) {
            val look=CharacterAppearance.starter(CharacterType.Female).copy(hair=hair,skin=CharacterTone.Honey)
            val pixels=atlas.pixels(characterSlices(look)).colors
            for((x,y) in listOf(30 to 27,39 to 22))
                assertEquals(skin,pixels[y*80+x],"$hair forehead at $x,$y")
        }
        val spaceBuns=CharacterAppearance.starter(CharacterType.Female).copy(hair=HairStyle.SpaceBuns)
        val pixels=atlas.pixels(characterSlices(spaceBuns)).colors
        for((x,y) in listOf(21 to 33,22 to 34,23 to 35))
            assertEquals(skin,pixels[y*80+x],"Space buns temple at $x,$y")
        val mohawk=CharacterAppearance.starter(CharacterType.Male).copy(hair=HairStyle.Mohawk)
        val scalp=atlas.pixels(characterSlices(mohawk).filter{
            characterAtlasKeys.getValue(it.resource)=="character_hair_mohawk_scalp"
        }).colors
        assertEquals(0,scalp[33*80+18],"Shaved scalp must end above the ear")
        assertEquals(0,scalp[33*80+61],"Shaved scalp must end above the ear")
    }

    @Test fun referenceBrowsAndNeutralMouthAreRestored() {
        val atlas=atlas()
        val faces=CharacterType.entries.map { type ->
            val suffix=if(type==CharacterType.Female) "female" else "male"
            val slices=characterSlices(CharacterAppearance.starter(type)).filter {
                characterAtlasKeys.getValue(it.resource) in setOf("character_brows_$suffix","character_face_$suffix")
            }
            atlas.pixels(slices).colors
        }
        for(y in 30..32)for(x in 25..55)
            assertEquals(faces[0][y*80+x],faces[1][y*80+x],"Reference brow at $x,$y")
        for(y in 50..51)for(x in 36..45)
            assertEquals(faces[0][y*80+x],faces[1][y*80+x],"Neutral mouth at $x,$y")
        assertTrue((25..35).all{faces[0][31*80+it]!=0},"Straight left brow")
    }

    @Test fun eyesKeepReferenceBandsAndLargerFemalePupils() {
        val atlas=atlas()
        for(type in CharacterType.entries) {
            val look=CharacterAppearance.starter(type)
            val slices=characterSlices(look)
            val whites=atlas.pixels(slices.filter{characterAtlasKeys.getValue(it.resource).startsWith("character_eyes_white_")}).colors
            val iris=atlas.pixels(slices.filter{characterAtlasKeys.getValue(it.resource) in setOf("character_eyes_male","character_eyes_female")}).colors
            val female=type==CharacterType.Female
            for(y in 35..43) {
                for(x in 27..(if(female)28 else 29))assertTrue(whites[y*80+x]!=0&&iris[y*80+x]==0)
                for(x in (if(female)29 else 30)..33)assertTrue(iris[y*80+x]!=0)
                for(x in 47..(if(female)51 else 50))assertTrue(iris[y*80+x]!=0)
                for(x in (if(female)52 else 51)..53)assertTrue(whites[y*80+x]!=0&&iris[y*80+x]==0)
            }
        }
    }

    @Test fun sprintSetUsesItsOwnFreeArtworkAndValidGeometry() {
        val atlas=atlas()
        for(type in CharacterType.entries) {
            val base=CharacterAppearance.starter(type)
            val sprint=base.withOutfit(StarterOutfit.Sprint)
            val keys=characterSlices(sprint).map{characterAtlasKeys.getValue(it.resource)}
            val suffix=if(type==CharacterType.Female)"female" else "male"
            assertTrue("character_top_zip_vest_$suffix" in keys)
            assertTrue("character_top_zip_vest_details" in keys)
            assertTrue("character_bottom_track_pants_$suffix" in keys)
            assertTrue("character_bottom_track_pants_details" in keys)
            assertFalse(atlas.pixels(characterSlices(base)).colors.contentEquals(atlas.pixels(characterSlices(sprint)).colors))
            val mesh=buildIndustrialCharacterMesh(sprint,atlas)
            assertTrue(mesh.vertices.all{it.isFinite()}&&mesh.bytes<1_500_000,"$type sprint mesh")
        }
    }

    @Test fun mohawkHasSeparateRaisedTipsAndClearsTheForehead() {
        val look=CharacterAppearance.starter(CharacterType.Male).copy(hair=HairStyle.Mohawk)
        val crest=atlas().pixels(characterSlices(look).filter{
            characterAtlasKeys.getValue(it.resource)=="character_hair_mohawk"
        }).colors
        val tips=(0 until 80).map{crest[6*80+it]!=0}
        val starts=tips.indices.count{tips[it]&&(it==0||!tips[it-1])}
        assertTrue(starts>=3,"The raised crest should have separate pointed tips")
        assertTrue((23*80 until 112*80).all{crest[it]==0},"The crest should stop above the forehead")
    }

    @Test fun mohawkScalpOutlineMatchesTheFaceAndLeavesTheForeheadClear() {
        val look=CharacterAppearance.starter(CharacterType.Male).copy(hair=HairStyle.Mohawk,skin=CharacterTone.Honey)
        val pixels=atlas().pixels(characterSlices(look)).colors
        val outline=0xFF1E1110.toInt()
        for(x in listOf(21,22,58,59))
            assertEquals(outline,pixels[21*80+x],"Thick scalp outline at $x")
        assertTrue((pixels[24*80+27] ushr 16 and 255)>150,"Keep the outline off the forehead")
    }

    @Test fun allOwnedCosmeticFitsHaveValidBoundedOfflineMeshes() {
        val atlas=atlas()
        val report=StringBuilder("type\tlook\ttriangles\tbytes\n")
        for(type in CharacterType.entries) {
            val base=CharacterAppearance.starter(type)
            val looks=listOf("Starter" to base)+CosmeticCatalog.map { it.name to it.look(base) }+
                listOf("Mixed" to base.copy(shopTop=ShopTop.Tech,shopBottom=ShopBottom.Cargo,
                    shopShoes=ShopShoes.Boots,headwear=Headwear.Crown,faceWear=FaceWear.RoundFrames,backWear=BackWear.AngelWings))
            for((name,look) in looks) {
                val pixels=atlas.pixels(characterSlices(look))
                val mesh=buildCharacterMesh(pixels.colors,pixels.attachments)
                assertTrue(mesh.vertexCount>0,"$type $name")
                assertTrue(mesh.bytes<1_500_000,"$type $name exceeds per-look budget: ${mesh.bytes}")
                assertTrue(mesh.vertices.all{it.isFinite()},"$type $name nonfinite vertex")
                for(i in 9 until mesh.vertices.size step 10) assertTrue(mesh.vertices[i].toInt() in 0..9)
                report.append("$type\t$name\t${mesh.vertexCount/3}\t${mesh.bytes}\n")
            }
        }
        File("build/reports/character-performance").apply{mkdirs()}.resolve("wardrobe-meshes.tsv").writeText(report.toString())
    }

    @Test fun hairHeadwearAndBackCosmeticsRetainTheirAttachment() {
        val atlas=atlas()
        for(type in CharacterType.entries) {
            val body=atlas.pixels(characterSlices(CharacterAppearance.starter(type))
                .filter{characterAtlasKeys.getValue(it.resource).contains("character_body_")})
            assertTrue(body.colors[91*80+19]!=0)
            assertTrue(body.colors[91*80+60]!=0)
            assertEquals(6,body.attachments[91*80+19],"The entire left hand must follow the forearm")
            assertEquals(7,body.attachments[91*80+60],"The entire right hand must follow the forearm")
        }
        val hair=atlas.pixels(characterSlices(CharacterAppearance.starter(CharacterType.Female).copy(hair=HairStyle.Long)))
        // Explicit hair/back descriptors attach the ENTIRE piece, including long tails.
        val hairSlices=characterSlices(CharacterAppearance.starter(CharacterType.Female).copy(hair=HairStyle.Long))
            .filter{characterAtlasKeys.getValue(it.resource).contains("hair")}
        val hairOnly=atlas.pixels(hairSlices)
        for(i in hairOnly.colors.indices) if(hairOnly.colors[i]!=0) assertEquals(0,hairOnly.attachments[i])
        val backSlices=characterSlices(CharacterAppearance().copy(backWear=BackWear.AngelWings))
            .filter{characterAtlasKeys.getValue(it.resource).contains("_back_")}
        val wings=atlas.pixels(backSlices)
        for(i in wings.colors.indices)if(wings.colors[i]!=0)assertEquals(1,wings.attachments[i])
        assertTrue(hair.colors.any{it!=0})
    }

    @Test fun greedyMeshRemovesInternalFacesAndPreservesCoverage() {
        val pixels=IntArray(8960)
        for(y in 60..69)for(x in 30..49)pixels[y*80+x]=-1
        val mesh=buildCharacterMesh(pixels)
        // One front rectangle plus four outline rectangles, two triangles each.
        assertEquals(30,mesh.vertexCount)
        val front=mesh.vertices.toList().chunked(10).filter{it[5]==1f}
        assertEquals(6,front.size)
        assertFailsWith<IllegalArgumentException>{CharacterAtlas.decode(byteArrayOf(1,2,3))}
        val data=File("src/commonMain/composeResources/files/character.atlas").readBytes()
        assertFailsWith<IllegalArgumentException>{CharacterAtlas.decode(data.copyOf(data.size-1))}
    }

    @Test fun allAnimationTransformsRemainRigidAndContinuousAtThirtyAndSixtyHz() {
        for(motion in CharacterMotion.entries)for(fps in listOf(30,60)) {
            val animator=CharacterAnimator()
            var previous:FloatArray?=null
            repeat(fps*10){frame->
                val pose=animator.sample(frame.toFloat()/fps,1f/fps,motion,frame.toFloat()/fps,false)
                for(b in 0..9)for(c in 0..2) {
                    val offset=b*16+c*4
                    val length=sqrt(pose[offset].pow(2)+pose[offset+1].pow(2)+pose[offset+2].pow(2))
                    assertTrue(abs(length-1f)<.00001f,"$motion/$fps non-rigid bone $b")
                }
                previous?.let { before -> assertTrue(pose.indices.maxOf{abs(pose[it]-before[it])}<.45f,"$motion/$fps snapped") }
                previous=pose
            }
        }
    }

    @Test fun reducedMotionIsStaticAndFrameBudgetHasHysteresis() {
        val a=CharacterAnimator().sample(0f,1f,CharacterMotion.Run,0f,true)
        val b=CharacterAnimator().sample(999f,1f,CharacterMotion.Celebrate,1f,true)
        assertContentEquals(a,b)
        val budget=FrameBudget()
        repeat(11){assertFalse(budget.record(25f))}
        assertTrue(budget.record(25f));assertEquals(30,budget.targetFps)
        repeat(239){assertFalse(budget.record(8f))}
        assertTrue(budget.record(8f));assertEquals(60,budget.targetFps)
    }

    @Test fun movingJointsShareTheirParentTransformAtTheSeam() {
        assertEquals(0f,characterSkinWeight(1,23f/56f))
        assertEquals(1f,characterSkinWeight(1,30f/56f))
        for((bone,y) in listOf(2 to 64f,3 to 64f,6 to 78f,7 to 78f,8 to 98f,9 to 98f)) {
            assertTrue(characterSkinWeight(bone,(112f-y)/56f)<.15f,"Bone $bone must meet its parent at the joint")
            assertEquals(1f,characterSkinWeight(bone,(112f-y-6f)/56f))
        }
    }

    @Test fun sustainedDeliveredFramePressureSelectsStableThirtyWithoutOscillation() {
        val stable=DeliveredFrameBudget()
        repeat(180){stable.record(1_000_000_000L+it*16_666_667L)}
        assertFalse(stable.low)
        val pressured=DeliveredFrameBudget()
        repeat(61){pressured.record(1_000_000_000L+it*21_000_000L)}
        assertTrue(pressured.low)
        repeat(300){pressured.record(4_000_000_000L+it*8_000_000L)}
        assertTrue(pressured.low)
        val paused=DeliveredFrameBudget()
        repeat(90){paused.record(1_000_000_000L+it*1_000_000_000L)}
        assertFalse(paused.low)
    }

    @Test fun loadingAnotherExerciseDoesNotPoisonItsAnimationDeliveryBudget() {
        val budget=DeliveredFrameBudget()
        var time=1_000_000_000L
        // Ten otherwise smooth short previews, with real loading gaps between them.
        repeat(10){exercise->
            time+=140_000_000L
            repeat(45){time+=16_666_667L;budget.record(time,"exercise-$exercise")}
        }
        assertFalse(budget.low,"One-time scene loading should not lower sustained playback quality")
        repeat(130){time+=22_000_000L;budget.record(time,"exercise-9")}
        assertTrue(budget.low,"Sustained pressure within the same exercise must still lower pacing")
    }
}
