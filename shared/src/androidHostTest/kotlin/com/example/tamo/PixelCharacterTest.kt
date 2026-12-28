package com.example.tamo

import com.example.tamo.character.*
import java.io.File
import kotlin.test.*

class PixelCharacterTest {
    private fun atlas() = CharacterAtlas.decode(File("src/commonMain/composeResources/files/character.atlas").readBytes())

    @Test fun flatSpritesKeepOriginalPixelsForBothTypesAndEquippedCosmetics() {
        val atlas = atlas()
        for (type in CharacterType.entries) {
            val starter = CharacterAppearance.starter(type)
            for (look in listOf(starter, starter.copy(headwear = Headwear.Crown,
                faceWear = FaceWear.RoundFrames, backWear = BackWear.AngelWings,
                shopTop = ShopTop.Tech, shopBottom = ShopBottom.Cargo, shopShoes = ShopShoes.Boots))) {
                val pixels = atlas.pixels(characterSlices(look))
                val mesh = buildPixelCharacterMesh(pixels)
                assertTrue(mesh.colors.isNotEmpty())
                assertEquals(mesh.colors.size * 2, mesh.xy.size)
                assertEquals(mesh.colors.size, mesh.bones.size)
                assertTrue(mesh.xy.all { it.isFinite() })
                assertTrue(mesh.bones.all { it in 0..9 })
                val original = pixels.colors.toSet()
                assertTrue(mesh.colors.all { it in original }, "2D artwork must retain original colors")
            }
        }
    }

    @Test fun originalMotionsAnimateTheFlatArtworkAndReducedMotionRemainsStill() {
        val atlas = atlas()
        for (type in CharacterType.entries) {
            val pixels = atlas.pixels(characterSlices(CharacterAppearance.starter(type)))
            val mesh = buildPixelCharacterMesh(pixels)
            for (motion in CharacterMotion.entries) {
                val animator = CharacterAnimator()
                val first = pixelCharacterPositions(mesh, animator.sample(0f, 1f / 30, motion, 0f, false), 400, 560)
                var changed = false
                for (i in 1..90) {
                    val current = pixelCharacterPositions(mesh, animator.sample(i / 30f, 1f / 30, motion, i / 30f, false), 400, 560)
                    assertTrue(current.all { it.isFinite() })
                    if (!first.contentEquals(current)) changed = true
                }
                assertTrue(changed, "$type/$motion must animate the 2D artwork")
            }
            val a = CharacterAnimator().sample(0f, 1f, CharacterMotion.Run, 0f, true)
            val b = CharacterAnimator().sample(100f, 1f, CharacterMotion.Celebrate, 1f, true)
            assertContentEquals(pixelCharacterPositions(mesh, a, 400, 560), pixelCharacterPositions(mesh, b, 400, 560))
        }
    }

    @Test fun expandedCharacterMotionsProduceDistinctPosesAndSafeBlinkRules() {
        assertEquals(8, CharacterMotion.entries.size)
        assertTrue(InteractiveEmoteSequence.containsAll(listOf(CharacterMotion.Wave, CharacterMotion.Flex, CharacterMotion.Jump, CharacterMotion.Celebrate, CharacterMotion.Stretch)))

        // Distinct motion displacement checks vs rest/idle
        fun sampleAfterSettle(motion: CharacterMotion, t: Float = 1.25f): FloatArray {
            val anim = CharacterAnimator()
            var pose = FloatArray(160)
            val steps = (t * 60).toInt().coerceAtLeast(1)
            for (s in 1..steps) pose = anim.sample(s / 60f, 1f / 60f, motion, s / 60f, false)
            return pose
        }
        val idle = sampleAfterSettle(CharacterMotion.Idle)
        val jumpPeak = sampleAfterSettle(CharacterMotion.Jump, 0.38f)
        assertTrue(jumpPeak[1 * 16 + 13] > idle[1 * 16 + 13] + 0.04f, "Jump must lift torso height above idle")

        // Natural blink cadence and facewear/helmet safety guards
        assertEquals(0f, blinkClosure(0f))
        assertTrue(blinkClosure(3.43f) > 0.7f, "Natural blink should close near cycle end")
        val starter = CharacterAppearance.starter(CharacterType.Male)
        assertTrue(starter.allowsEyeBlink())
        assertFalse(starter.copy(faceWear = FaceWear.Shades).allowsEyeBlink())
        assertFalse(starter.copy(headwear = Headwear.RustedHelm).allowsEyeBlink())
        assertFalse(starter.copy(costume = CostumeStyle.AshenWarden, helmetVisible = true).allowsEyeBlink())
        assertTrue(starter.copy(costume = CostumeStyle.AshenWarden, helmetVisible = false).allowsEyeBlink())
    }
}
