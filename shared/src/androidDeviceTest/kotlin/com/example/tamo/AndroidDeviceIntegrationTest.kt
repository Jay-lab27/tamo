package com.example.tamo

import android.content.Context
import android.graphics.Bitmap
import android.util.AtomicFile
import androidx.test.platform.app.InstrumentationRegistry
import com.example.tamo.game.*
import com.example.tamo.ui.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.modules.SqlTileWriter
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

class AndroidDeviceIntegrationTest {
    private fun appContext(): Context = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext

    @Test
    fun stateAndAchievementsSurviveAtomicFileRestartOnAndroid() {
        val ctx = appContext()
        val testFile = File(ctx.filesDir, "instrumented-tamo-verify.txt")
        if (testFile.exists()) testFile.delete()
        val atomic = AtomicFile(testFile)

        val original = PrototypeState(false).apply {
            name = "QA Athlete"
            setupCompleted = true
            onboarding = false
            weightUnit = "kg"
        }
        original.startWorkout(DemoRoutines.first())
        original.changeSet("Barbell bench press", 0) { it.copy(kg = "60", reps = "8", done = true) }
        assertTrue(original.saveWorkout())
        assertTrue("workout_first" in original.unlockedAchievements)
        assertTrue("dev_journey_started" in original.unlockedAchievements)

        val payload = original.savedText()
        val stream = atomic.startWrite()
        stream.write(payload.toByteArray(Charsets.UTF_8))
        atomic.finishWrite(stream)

        val loadedText = atomic.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(loadedText))
        assertEquals("QA Athlete", restored.name)
        assertEquals(original.xp, restored.xp)
        assertEquals(original.unlockedAchievements.keys.toSet(), restored.unlockedAchievements.keys.toSet())
        assertEquals(1, restored.savedWorkouts.size)

        // Clean up verification file so device state stays untouched
        testFile.delete()
    }

    @Test
    fun builtIn156ExercisesAndCoachOfflineRunCleanlyOnDevice() {
        assertEquals(156, DemoExercises.size)
        val s = PrototypeState(false)
        val safetyReply = PersonalCoachEngine.converse(s, "I feel sharp chest pain and dizziness")
        assertTrue(safetyReply.tag.startsWith("SAFETY"))

        val routineReply = PersonalCoachEngine.converse(s, "Give me a 20 min dumbbell upper body workout")
        assertTrue(routineReply.text.isNotBlank())
        assertFalse(routineReply.text.contains("```"))
    }

    @Test
    fun folkloreAtlasSpritesSkinsAndMetaPersistOnAndroid() {
        val atlas = FolkloreAtlas()
        assertEquals(RealmTheme.entries.size, atlas.realmGroundTiles.size)
        for (enemy in EnemyType.entries) {
            val base = atlas.spriteFor(enemy, null, elite = false)
            assertTrue(base.w > 0 && base.h > 0)
            val eliteSp = atlas.spriteFor(enemy, null, elite = true)
            assertTrue(eliteSp.w > 0 && eliteSp.h > 0)
            for (skin in FolkloreCatalog.skinsFor(enemy)) {
                val skinSp = atlas.spriteFor(enemy, skin, elite = false)
                assertTrue(skinSp.w > 0 && skinSp.h > 0)
            }
        }

        val ctx = appContext()
        val testFile = File(ctx.filesDir, "instrumented-folklore-verify.txt")
        if (testFile.exists()) testFile.delete()
        val atomic = AtomicFile(testFile)

        val s = PrototypeState(false).apply {
            name = "Myth Hunter"
            setupCompleted = true
            onboarding = false
        }
        s.folkloreMeta.recordEnemyKill(EnemyType.Bakunawa, elite = false)
        s.folkloreMeta.cosmeticFragments = 125
        s.folkloreMeta.equippedWeaponSkin = WeaponSkinId.BathalaGold
        s.folkloreMeta.selectedRealm = RealmTheme.VolcanicWasteland
        val stream = atomic.startWrite()
        stream.write(s.savedText().toByteArray(Charsets.UTF_8))
        atomic.finishWrite(stream)

        val loaded = atomic.openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        val restored = PrototypeState(false)
        assertTrue(restored.restoreText(loaded))
        assertEquals(125, restored.folkloreMeta.cosmeticFragments)
        assertEquals(WeaponSkinId.BathalaGold, restored.folkloreMeta.equippedWeaponSkin)
        assertEquals(RealmTheme.VolcanicWasteland, restored.folkloreMeta.selectedRealm)
        assertTrue(EnemyType.Bakunawa in restored.folkloreMeta.discoveredEnemies)
        testFile.delete()
    }

    @Test
    fun mapTileCachePersistsOfflineAndResetsSafelyWithoutCrash() = runBlocking {
        val ctx = appContext()
        OsmConfigInitializer.ensureInitialized(ctx)
        val config = Configuration.getInstance()
        assertTrue(config.osmdroidTileCache.absolutePath.contains("osmdroid"))
        assertTrue((config.expirationOverrideDuration ?: 0L) >= 30L * 24L * 3600L * 1000L)

        // Write a real 256x256 PNG tile into osmdroid SqlTileWriter offline storage
        val bmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.DKGRAY)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        val pngBytes = out.toByteArray()
        assertTrue(isValidRasterTileBytes(pngBytes))

        val writer = SqlTileWriter()
        val tileIdx = MapTileIndex.getTileIndex(15, 27392, 15064)
        ByteArrayInputStream(pngBytes).use { stream ->
            writer.saveFile(TileSourceFactory.DEFAULT_TILE_SOURCE, tileIdx, stream, System.currentTimeMillis() + 86_400_000L)
        }
        assertTrue(
            "Expected tile write into persistent SQLite cache",
            writer.exists(TileSourceFactory.DEFAULT_TILE_SOURCE, tileIdx)
        )
        writer.refreshDb()
        writer.onDetach()

        OsmTileCacheCoordinator.refreshStats(ctx)
        val populated = OsmTileCacheCoordinator.stateFlow.value
        assertTrue(populated.supported)
        assertTrue("Cached bytes must be > 0 after tile write", populated.cachedBytes > 0L)
        assertTrue("Tile count must be >= 1 after tile write", populated.tileCount >= 1)

        // Verify clearing helper when online/offline logic respects eligibility
        assertFalse(canSafelyClearMapCache(isOnline = false, cachedBytes = populated.cachedBytes))
        assertTrue(canSafelyClearMapCache(isOnline = true, cachedBytes = populated.cachedBytes))

        // Instantiate MapView on main thread cleanly, attach location & detach cleanly
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val map = MapView(ctx).apply {
                setUseDataConnection(false)
                controller.setZoom(16.0)
                controller.setCenter(GeoPoint(14.5600, 121.0180))
                onResume()
                onPause()
                overlays.clear()
                onDetach()
            }
            assertEquals(16.0, map.zoomLevelDouble, 0.5)
        }

        // Reset sync safely wipes open SQLite cache without crashing subsequent writes
        OsmTileCacheCoordinator.resetAllSync(ctx)
        OsmTileCacheCoordinator.refreshStats(ctx)
        assertEquals(0L, OsmTileCacheCoordinator.stateFlow.value.cachedBytes)
        assertEquals(0, OsmTileCacheCoordinator.stateFlow.value.tileCount)

        // Confirm subsequent tile write into fresh DB works without SQLite closed/readonly errors
        val writerAfter = SqlTileWriter()
        ByteArrayInputStream(pngBytes).use { stream ->
            writerAfter.saveFile(TileSourceFactory.DEFAULT_TILE_SOURCE, tileIdx, stream, System.currentTimeMillis() + 86_400_000L)
        }
        assertTrue(
            "Tile write after resetAllSync must succeed cleanly",
            writerAfter.exists(TileSourceFactory.DEFAULT_TILE_SOURCE, tileIdx)
        )
        writerAfter.refreshDb()
        writerAfter.onDetach()

        OsmTileCacheCoordinator.resetAllSync(ctx)
    }
}
