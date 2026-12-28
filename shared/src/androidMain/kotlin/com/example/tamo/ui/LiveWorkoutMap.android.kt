package com.example.tamo.ui

import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.modules.SqlTileWriter
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.math.asinh
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.tan

internal object OsmConfigInitializer {
    @Volatile
    private var initialized = false

    @Volatile
    var arcgisToken: String = ""
        private set

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            val tokenResId = appCtx.resources.getIdentifier("tamo_arcgis_token", "string", appCtx.packageName)
            if (tokenResId != 0) {
                arcgisToken = runCatching { appCtx.getString(tokenResId).trim() }.getOrDefault("")
            }
            val config = Configuration.getInstance()
            val prefs = appCtx.getSharedPreferences("tamo_osmdroid_prefs", Context.MODE_PRIVATE)
            config.load(appCtx, prefs)
            config.userAgentValue = "TaMoFitness/1.0 (${appCtx.packageName}; Android)"
            // Keep cached map tiles in filesDir/osmdroid (persistent across low-storage cache clears, excluded from Auto Backup)
            val basePath = File(appCtx.filesDir, "osmdroid").apply { mkdirs() }
            val tileCache = File(basePath, "tiles").apply { mkdirs() }
            config.osmdroidBasePath = basePath
            config.osmdroidTileCache = tileCache
            // Remove legacy cacheDir tiles and any poisoned z18/19 or ocean placeholder tiles once
            val purgedMarker = File(basePath, ".purged_tiles_v5")
            if (!purgedMarker.exists()) {
                OsmTilePrewarmer.closeAndResetStaticDb()
                runCatching { File(appCtx.cacheDir, "osmdroid").deleteRecursively() }
                tileCache.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
                runCatching { purgedMarker.createNewFile() }
            }
            // Bounded disk cache (120 MB max / 90 MB trim target) and 30-day offline expiry override
            config.tileFileSystemCacheMaxBytes = 120L * 1024L * 1024L
            config.tileFileSystemCacheTrimBytes = 90L * 1024L * 1024L
            config.expirationOverrideDuration = 30L * 24L * 3600L * 1000L
            config.tileDownloadThreads = 4.toShort()
            config.tileFileSystemThreads = 4.toShort()
            config.isMapViewHardwareAccelerated = true
            SqlTileWriter.setCleanupOnStart(false)
            initialized = true
        }
    }
}

// Esri World Street/Topo frequently return "Map data not yet available" 200 OK placeholder PNGs at z18-19 in regional areas.
// Capping the tile source at z17 lets osmdroid's MapTileApproximater upscale cached z17 tiles cleanly when zoomed to 18-19.5.
private val EsriWorldStreetTileSource = object : OnlineTileSourceBase(
    "EsriWorldStreet",
    0,
    17,
    256,
    "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/"),
    "© Esri, OpenStreetMap contributors"
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val base = "$baseUrl${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}"
        val tok = OsmConfigInitializer.arcgisToken
        return if (tok.isNotBlank()) "$base?token=${android.net.Uri.encode(tok)}" else base
    }
}

private val EsriWorldTopoTileSource = object : OnlineTileSourceBase(
    "EsriWorldTopo",
    0,
    17,
    256,
    "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Topo_Map/MapServer/tile/"),
    "© Esri, OpenStreetMap contributors"
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val base = "$baseUrl${MapTileIndex.getZoom(pMapTileIndex)}/${MapTileIndex.getY(pMapTileIndex)}/${MapTileIndex.getX(pMapTileIndex)}"
        val tok = OsmConfigInitializer.arcgisToken
        return if (tok.isNotBlank()) "$base?token=${android.net.Uri.encode(tok)}" else base
    }
}

internal object OsmTilePrewarmer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    internal val dbLock = Any()

    @Volatile
    private var sharedWriter: SqlTileWriter? = null

    @Volatile
    private var lastGridKey: String = ""

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    var onTilesSaved: (() -> Unit)? = null

    private fun tileCoords(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val latRad = Math.toRadians(clampedLat)
        val n = 1 shl zoom
        val x = (((lon + 180.0) / 360.0) * n).toInt().coerceIn(0, n - 1)
        val y = ((1.0 - asinh(tan(latRad)) / Math.PI) / 2.0 * n).toInt().coerceIn(0, n - 1)
        return x to y
    }

    private fun writer(): SqlTileWriter? {
        sharedWriter?.let { return it }
        return synchronized(dbLock) {
            sharedWriter ?: runCatching { SqlTileWriter() }.getOrNull()?.also { sharedWriter = it }
        }
    }

    private fun isDecodableRasterTile(bytes: ByteArray): Boolean {
        if (!isValidRasterTileBytes(bytes)) return false
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
            opts.outWidth >= 64 && opts.outHeight >= 64
        }.getOrDefault(false)
    }

    fun resetGridThrottle() {
        lastGridKey = ""
    }

    suspend fun pauseAndDetachWriter() {
        val jobToCancel = activeJob
        activeJob = null
        if (jobToCancel != null) {
            runCatching { jobToCancel.cancelAndJoin() }
        }
        closeAndResetStaticDb()
    }

    fun forceCancelAndDetachSync() {
        activeJob?.cancel()
        activeJob = null
        closeAndResetStaticDb()
    }

    /**
     * Closes osmdroid's process-wide static SQLiteDatabase (SqlTileWriter.mDb).
     * Note: SqlTileWriter.onDetach() is a no-op in osmdroid 6.1.20; refreshDb() is required
     * before unlinking cache.db so subsequent writers do not keep an unlinked/closed FD.
     */
    fun closeAndResetStaticDb() {
        synchronized(dbLock) {
            closeAndResetStaticDbLocked()
        }
    }

    internal fun closeAndResetStaticDbLocked() {
        runCatching {
            SqlTileWriter.setCleanupOnStart(false)
            val w = sharedWriter ?: SqlTileWriter()
            w.refreshDb()
            w.onDetach()
        }
        sharedWriter = null
        lastGridKey = ""
    }

    fun prewarmAround(
        context: Context,
        lat: Double,
        lon: Double,
        mapLayer: MapLayerStyle = MapLayerStyle.Slate,
        routeAnchors: List<ShareRoutePoint> = emptyList(),
        forceRetry: Boolean = false
    ) {
        if (!lat.isFinite() || !lon.isFinite()) return
        val appCtx = context.applicationContext
        if (!checkNetworkAvailable(appCtx)) return
        val source = if (mapLayer == MapLayerStyle.Topo) EsriWorldTopoTileSource else EsriWorldStreetTileSource
        val key = "${source.name()}_${(lat * 300.0).roundToInt()}_${(lon * 300.0).roundToInt()}_${routeAnchors.size}"
        if (!forceRetry && key == lastGridKey) return
        lastGridKey = key

        val prevJob = activeJob
        activeJob = scope.launch {
            if (prevJob != null && prevJob.isActive) {
                runCatching { prevJob.cancel() }
            }
            runCatching {
                OsmConfigInitializer.ensureInitialized(appCtx)
                val anchors = buildList {
                    add(ShareRoutePoint(lat, lon))
                    if (routeAnchors.size >= 2) {
                        add(routeAnchors.first())
                        add(routeAnchors[routeAnchors.size / 3])
                        add(routeAnchors[(routeAnchors.size * 2) / 3])
                        add(routeAnchors.last())
                    }
                }.distinctBy { "${(it.lat * 250.0).roundToInt()}_${(it.lon * 250.0).roundToInt()}" }.take(4)

                val userAgent = Configuration.getInstance().userAgentValue.ifBlank { "TaMoFitness/1.0" }
                val expires = System.currentTimeMillis() + 30L * 24L * 3600L * 1000L
                val zoomRadii = listOf(14 to 0, 15 to 1, 16 to 1, 17 to 1)
                var savedAny = false

                for (anchor in anchors) {
                    if (!isActive || !checkNetworkAvailable(appCtx)) break
                    val tileWriter = writer() ?: return@runCatching
                    for ((z, radius) in zoomRadii) {
                        val (cx, cy) = tileCoords(anchor.lat, anchor.lon, z)
                        val maxCoord = (1 shl z) - 1
                        for (dx in -radius..radius) {
                            for (dy in -radius..radius) {
                                if (!isActive || OsmTileCacheCoordinator.isClearing()) return@runCatching
                                val x = cx + dx
                                val y = cy + dy
                                if (x !in 0..maxCoord || y !in 0..maxCoord) continue
                                val idx = MapTileIndex.getTileIndex(z, x, y)
                                val alreadyCached = synchronized(dbLock) {
                                    runCatching { tileWriter.exists(source, idx) }.getOrDefault(false)
                                }
                                if (alreadyCached) continue

                                val urlStr = source.getTileURLString(idx)
                                var conn: HttpURLConnection? = null
                                try {
                                    conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                                        connectTimeout = 4000
                                        readTimeout = 4000
                                        setRequestProperty("User-Agent", userAgent)
                                    }
                                    if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                                        val bytes = conn.inputStream.use { it.readBytes() }
                                        if (isDecodableRasterTile(bytes) && !OsmTileCacheCoordinator.isClearing() && isActive) {
                                            val w = writer() ?: continue
                                            val stored = synchronized(dbLock) {
                                                runCatching {
                                                    ByteArrayInputStream(bytes).use { stream ->
                                                        // SqlTileWriter.saveFile() returns false even on success in osmdroid 6.1.20;
                                                        // confirm row persistence directly via exists().
                                                        w.saveFile(source, idx, stream, expires)
                                                    }
                                                    w.exists(source, idx)
                                                }.getOrDefault(false)
                                            }
                                            if (stored) savedAny = true
                                        }
                                    }
                                } catch (_: Throwable) {
                                    // Swallow transient offline/IO failures without crashing
                                } finally {
                                    runCatching { conn?.disconnect() }
                                }
                            }
                        }
                    }
                }
                if (savedAny) onTilesSaved?.invoke()
            }
        }
    }
}

/**
 * Coordinates live MapView attachments, disk cache metrics, connectivity observation,
 * and atomic online-only cache clearing so MapViews never crash against closed/deleted DB files.
 */
internal object OsmTileCacheCoordinator {
    private val attachedViews = CopyOnWriteArraySet<MapView>()
    private val _state = MutableStateFlow(MapTileCacheState(supported = true))
    val stateFlow: StateFlow<MapTileCacheState> = _state.asStateFlow()

    @Volatile
    private var clearing = false

    @Volatile
    private var networkRegistered = false

    @Volatile
    private var registeredCtx: Context? = null

    private val clearMutex = kotlinx.coroutines.sync.Mutex()

    init {
        OsmTilePrewarmer.onTilesSaved = {
            registeredCtx?.let { refreshStats(it) }
        }
    }

    fun isClearing(): Boolean = clearing

    fun registerView(view: MapView) {
        attachedViews.add(view)
    }

    fun unregisterView(view: MapView) {
        attachedViews.remove(view)
    }

    fun ensureNetworkObserver(context: Context) {
        val appCtx = context.applicationContext
        registeredCtx = appCtx
        if (networkRegistered) return
        synchronized(this) {
            if (networkRegistered) return
            val initialOnline = checkNetworkAvailable(appCtx)
            _state.value = _state.value.copy(supported = true, isOnline = initialOnline)
            runCatching {
                val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                    ?: return@runCatching
                val req = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                cm.registerNetworkCallback(req, object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        val nowOnline = checkNetworkAvailable(appCtx)
                        if (nowOnline) {
                            OsmTilePrewarmer.resetGridThrottle()
                            _state.value = _state.value.copy(isOnline = true)
                        }
                    }

                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        val nowOnline = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        _state.value = _state.value.copy(isOnline = nowOnline)
                    }

                    override fun onLost(network: Network) {
                        _state.value = _state.value.copy(isOnline = checkNetworkAvailable(appCtx))
                    }
                })
                networkRegistered = true
            }
        }
    }

    fun refreshStats(context: Context) {
        val appCtx = context.applicationContext
        registeredCtx = appCtx
        ensureNetworkObserver(appCtx)
        OsmConfigInitializer.ensureInitialized(appCtx)
        val online = checkNetworkAvailable(appCtx)
        val stats = readDiskTileStats(appCtx)
        _state.value = _state.value.copy(
            supported = true,
            isOnline = online,
            cachedBytes = stats.first,
            tileCount = stats.second
        )
    }

    private fun tilesDir(context: Context): File = File(File(context.filesDir, "osmdroid"), "tiles")

    private fun legacyCacheDir(context: Context): File = File(context.cacheDir, "osmdroid")

    private fun readDiskTileStats(context: Context): Pair<Long, Int> {
        return runCatching {
            val tiles = tilesDir(context)
            val legacy = legacyCacheDir(context)
            var totalBytes = 0L
            if (tiles.exists()) {
                tiles.walkTopDown().filter { it.isFile }.forEach { totalBytes += it.length() }
            }
            if (legacy.exists()) {
                legacy.walkTopDown().filter { it.isFile }.forEach { totalBytes += it.length() }
            }
            val dbFile = File(tiles, "cache.db")
            val count = if (dbFile.exists() && dbFile.length() > 0L) {
                synchronized(OsmTilePrewarmer.dbLock) {
                    runCatching {
                        SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                            DatabaseUtils.queryNumEntries(db, "tiles").toInt().coerceAtLeast(0)
                        }
                    }.getOrDefault(0)
                }
            } else 0
            totalBytes to count
        }.getOrDefault(0L to 0)
    }

    suspend fun clearCacheWhenOnline(context: Context): MapCacheClearResult {
        val appCtx = context.applicationContext
        registeredCtx = appCtx
        OsmConfigInitializer.ensureInitialized(appCtx)

        val onlineNow = checkNetworkAvailable(appCtx)
        val currentStats = readDiskTileStats(appCtx)
        _state.value = _state.value.copy(
            isOnline = onlineNow,
            cachedBytes = currentStats.first,
            tileCount = currentStats.second
        )

        if (!onlineNow) {
            _state.value = _state.value.copy(
                lastStatus = "Offline — cached maps kept safe. Reconnect to clear."
            )
            return MapCacheClearResult.OfflineProtected
        }
        if (currentStats.first <= 0L) {
            _state.value = _state.value.copy(lastStatus = "Map cache is already empty")
            return MapCacheClearResult.NothingToClear
        }
        if (!clearMutex.tryLock()) return MapCacheClearResult.Busy

        return try {
            clearing = true
            _state.value = _state.value.copy(isClearing = true, lastStatus = "Clearing cached tiles…")

            // 1. Cancel any active prewarm coroutine & close shared SqlTileWriter
            OsmTilePrewarmer.pauseAndDetachWriter()

            // 2. Detach/clear in-memory caches and open SqlTileWriter handles on every live MapView on Main
            withContext(Dispatchers.Main) {
                attachedViews.toList().forEach { v ->
                    runCatching {
                        v.setUseDataConnection(false)
                        v.onPause()
                        v.tileProvider.clearTileCache()
                        v.tileProvider.detach()
                    }
                }
            }

            // 3. Close static SQLite handle and delete tile database & cache files safely under dbLock
            val wipeOk = withContext(Dispatchers.IO) {
                synchronized(OsmTilePrewarmer.dbLock) {
                    OsmTilePrewarmer.closeAndResetStaticDbLocked()
                    wipeDirectoriesSafe(tilesDir(appCtx), legacyCacheDir(appCtx))
                }
            }

            val updatedStats = withContext(Dispatchers.IO) { readDiskTileStats(appCtx) }
            val nextRev = _state.value.cacheRevision + 1
            _state.value = _state.value.copy(
                isOnline = checkNetworkAvailable(appCtx),
                cachedBytes = updatedStats.first,
                tileCount = updatedStats.second,
                isClearing = false,
                cacheRevision = nextRev,
                lastStatus = if (wipeOk) "Cache cleared · refreshing online tiles" else "Clear partial"
            )
            if (wipeOk) MapCacheClearResult.Cleared else MapCacheClearResult.Failed
        } catch (_: Throwable) {
            _state.value = _state.value.copy(
                isClearing = false,
                lastStatus = "Could not clear map cache"
            )
            MapCacheClearResult.Failed
        } finally {
            clearing = false
            clearMutex.unlock()
        }
    }

    /** Used by DeviceDataCleaner during full erase to avoid leaving stale SqlTileWriter handles open. */
    fun resetAllSync(context: Context) {
        val appCtx = context.applicationContext
        clearing = true
        try {
            OsmTilePrewarmer.forceCancelAndDetachSync()
            attachedViews.toList().forEach { v ->
                runCatching {
                    v.setUseDataConnection(false)
                    v.tileProvider.clearTileCache()
                    v.tileProvider.detach()
                }
            }
            synchronized(OsmTilePrewarmer.dbLock) {
                OsmTilePrewarmer.closeAndResetStaticDbLocked()
                wipeDirectoriesSafe(tilesDir(appCtx), legacyCacheDir(appCtx))
                runCatching { File(appCtx.filesDir, "osmdroid").deleteRecursively() }
            }
            _state.value = _state.value.copy(
                cachedBytes = 0L,
                tileCount = 0,
                cacheRevision = _state.value.cacheRevision + 1,
                lastStatus = ""
            )
        } finally {
            clearing = false
        }
    }

    internal fun wipeDirectoriesSafe(tilesDir: File, legacyDir: File): Boolean {
        var ok = true
        runCatching {
            if (legacyDir.exists() && !legacyDir.deleteRecursively()) ok = false
        }.onFailure { ok = false }
        runCatching {
            if (tilesDir.exists()) {
                tilesDir.listFiles()?.forEach { child ->
                    val deleted = if (child.isDirectory) child.deleteRecursively() else child.delete()
                    if (!deleted) ok = false
                }
            }
            tilesDir.mkdirs()
        }.onFailure { ok = false }
        return ok
    }
}

private fun createMonoDarkFilter(): ColorMatrixColorFilter {
    val invert = ColorMatrix(
        floatArrayOf(
            -0.90f, 0f, 0f, 0f, 236f,
            0f, -0.90f, 0f, 0f, 236f,
            0f, 0f, -0.90f, 0f, 236f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    invert.postConcat(ColorMatrix().apply { setSaturation(0f) })
    return ColorMatrixColorFilter(invert)
}

private fun createMonoLightFilter(): ColorMatrixColorFilter {
    return ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
}

private fun createDotDrawable(
    context: Context,
    outerColor: Int,
    innerColor: Int,
    haloColor: Int,
    sizeDp: Int
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val px = (sizeDp * density).toInt().coerceAtLeast(24)
    val bitmap = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = px / 2f
    val cy = px / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = haloColor
    canvas.drawCircle(cx, cy, px * 0.46f, paint)

    paint.color = outerColor
    canvas.drawCircle(cx, cy, px * 0.28f, paint)

    paint.color = innerColor
    canvas.drawCircle(cx, cy, px * 0.16f, paint)

    return BitmapDrawable(context.resources, bitmap)
}

internal fun checkNetworkAvailable(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}

private fun decimateRoutePoints(points: List<ShareRoutePoint>, maxCount: Int = 1200): List<GeoPoint> {
    if (points.isEmpty()) return emptyList()
    val step = if (points.size <= maxCount) 1 else (points.size + maxCount - 1) / maxCount
    return buildList {
        var i = 0
        while (i < points.size) {
            val pt = points[i]
            if (pt.lat.isFinite() && pt.lon.isFinite()) {
                add(GeoPoint(pt.lat.coerceIn(-85.0511, 85.0511), pt.lon.coerceIn(-180.0, 180.0)))
            }
            i += step
        }
        val last = points.last()
        if (last.lat.isFinite() && last.lon.isFinite()) {
            val geoLast = GeoPoint(last.lat.coerceIn(-85.0511, 85.0511), last.lon.coerceIn(-180.0, 180.0))
            if (lastOrNull() != geoLast) add(geoLast)
        }
    }
}

private fun applyMapStyle(
    mapView: MapView,
    mapLayer: MapLayerStyle,
    darkFilter: ColorMatrixColorFilter,
    lightFilter: ColorMatrixColorFilter
) {
    runCatching {
        val tilesOverlay = mapView.overlayManager.tilesOverlay
        when (mapLayer) {
            MapLayerStyle.Slate -> {
                if (mapView.tileProvider.tileSource !== EsriWorldStreetTileSource) {
                    mapView.setTileSource(EsriWorldStreetTileSource)
                }
                // Inverted by darkFilter into subtle #18181A surface + #2F2F34 hairline offline grid
                tilesOverlay.loadingBackgroundColor = AndroidColor.rgb(235, 235, 235)
                tilesOverlay.loadingLineColor = AndroidColor.rgb(210, 210, 210)
                tilesOverlay.setColorFilter(darkFilter)
            }
            MapLayerStyle.Classic -> {
                if (mapView.tileProvider.tileSource !== EsriWorldStreetTileSource) {
                    mapView.setTileSource(EsriWorldStreetTileSource)
                }
                tilesOverlay.loadingBackgroundColor = AndroidColor.rgb(243, 243, 241)
                tilesOverlay.loadingLineColor = AndroidColor.rgb(220, 220, 216)
                tilesOverlay.setColorFilter(lightFilter)
            }
            MapLayerStyle.Topo -> {
                if (mapView.tileProvider.tileSource !== EsriWorldTopoTileSource) {
                    mapView.setTileSource(EsriWorldTopoTileSource)
                }
                tilesOverlay.loadingBackgroundColor = AndroidColor.rgb(28, 32, 28)
                tilesOverlay.loadingLineColor = AndroidColor.rgb(46, 52, 46)
                tilesOverlay.setColorFilter(null)
            }
        }
        mapView.invalidate()
    }
}

@Composable
actual fun LiveWorkoutMap(
    routePoints: List<ShareRoutePoint>,
    currentLocation: ShareRoutePoint?,
    mapLayer: MapLayerStyle,
    followUser: Boolean,
    recenterTrigger: Int,
    onUserPan: () -> Unit,
    onTileLoadIssue: (Boolean) -> Unit,
    allowOnlineTiles: Boolean,
    replayPoint: ShareRoutePoint?,
    mapOrientationDeg: Float,
    zoomDeltaTrigger: Int,
    zoomDeltaStep: Double,
    modifier: Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnUserPan by rememberUpdatedState(onUserPan)
    val latestOnTileIssue by rememberUpdatedState(onTileLoadIssue)

    remember(context) {
        OsmConfigInitializer.ensureInitialized(context)
        OsmTileCacheCoordinator.refreshStats(context)
        true
    }

    val cacheState = OsmTileCacheCoordinator.stateFlow.value.let {
        val stateHolder = remember { mutableStateOf(it) }
        LaunchedEffect(Unit) {
            OsmTileCacheCoordinator.stateFlow.collect { latest -> stateHolder.value = latest }
        }
        stateHolder.value
    }

    val monoDarkFilter = remember { createMonoDarkFilter() }
    val monoLightFilter = remember { createMonoLightFilter() }
    val startIcon = remember(context) {
        createDotDrawable(
            context = context,
            outerColor = AndroidColor.WHITE,
            innerColor = AndroidColor.parseColor("#34D399"),
            haloColor = AndroidColor.argb(65, 52, 211, 153),
            sizeDp = 28
        )
    }
    val userIcon = remember(context) {
        createDotDrawable(
            context = context,
            outerColor = AndroidColor.WHITE,
            innerColor = AndroidColor.parseColor("#D71921"),
            haloColor = AndroidColor.argb(80, 215, 25, 33),
            sizeDp = 34
        )
    }
    val replayIcon = remember(context) {
        createDotDrawable(
            context = context,
            outerColor = AndroidColor.WHITE,
            innerColor = AndroidColor.parseColor("#F59E0B"),
            haloColor = AndroidColor.argb(95, 245, 158, 11),
            sizeDp = 34
        )
    }

    var activeMapView by remember { mutableStateOf<MapView?>(null) }
    var hasCenteredOnce by remember { mutableStateOf(false) }
    var lastHandledRecenter by remember { mutableIntStateOf(0) }
    var lastHandledZoomDelta by remember { mutableIntStateOf(0) }
    var savedCenter by remember { mutableStateOf<GeoPoint?>(null) }
    var savedZoom by remember { mutableDoubleStateOf(16.0) }

    // React to live connectivity transitions & prewarm automatically whenever internet is active
    LaunchedEffect(allowOnlineTiles, cacheState.isOnline, mapLayer, cacheState.cacheRevision) {
        val offlineOrDisabled = !allowOnlineTiles || !cacheState.isOnline
        latestOnTileIssue(offlineOrDisabled)
        val view = activeMapView
        if (view != null) {
            runCatching {
                view.setUseDataConnection(allowOnlineTiles && cacheState.isOnline && !cacheState.isClearing)
                if (allowOnlineTiles && cacheState.isOnline && !cacheState.isClearing) {
                    view.tileProvider.clearTileCache()
                    applyMapStyle(view, mapLayer, monoDarkFilter, monoLightFilter)
                }
            }
        }
    }

    LaunchedEffect(allowOnlineTiles, cacheState.isOnline, cacheState.cacheRevision, mapLayer, currentLocation?.lat, currentLocation?.lon, routePoints.size) {
        if (allowOnlineTiles && cacheState.isOnline && !cacheState.isClearing) {
            val loc = currentLocation ?: routePoints.lastOrNull()
            if (loc != null && loc.lat.isFinite() && loc.lon.isFinite()) {
                OsmTilePrewarmer.prewarmAround(
                    context = context,
                    lat = loc.lat,
                    lon = loc.lon,
                    mapLayer = mapLayer,
                    routeAnchors = routePoints,
                    forceRetry = false
                )
            }
        }
    }

    DisposableEffect(lifecycleOwner, activeMapView) {
        val view = activeMapView
        if (view == null) return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            runCatching {
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        view.onResume()
                        OsmTileCacheCoordinator.refreshStats(context)
                    }
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    else -> Unit
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(activeMapView, mapLayer, allowOnlineTiles, cacheState.isOnline) {
        val view = activeMapView ?: return@LaunchedEffect
        view.setUseDataConnection(allowOnlineTiles && cacheState.isOnline && !cacheState.isClearing)
        applyMapStyle(view, mapLayer, monoDarkFilter, monoLightFilter)
    }

    key(cacheState.cacheRevision) {
        AndroidView(
            factory = { ctx ->
                MapView(ctx).apply {
                    val glowPolyline = Polyline().apply {
                        outlinePaint.color = AndroidColor.argb(64, 215, 25, 33)
                        outlinePaint.strokeWidth = 22f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        outlinePaint.isAntiAlias = true
                    }
                    val routePolyline = Polyline().apply {
                        outlinePaint.color = AndroidColor.parseColor("#D71921")
                        outlinePaint.strokeWidth = 10f
                        outlinePaint.strokeCap = Paint.Cap.ROUND
                        outlinePaint.strokeJoin = Paint.Join.ROUND
                        outlinePaint.isAntiAlias = true
                    }
                    val startMarker = Marker(this).apply {
                        icon = startIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                        title = "Start"
                    }
                    val userMarker = Marker(this).apply {
                        icon = userIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                        title = "Current / Finish"
                    }
                    val replayMarker = Marker(this).apply {
                        icon = replayIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        infoWindow = null
                        title = "Replay"
                        isEnabled = false
                    }

                    (tileProvider as? MapTileProviderBasic)?.setOfflineFirst(true)
                    setUseDataConnection(allowOnlineTiles && cacheState.isOnline && !cacheState.isClearing)
                    isTilesScaledToDpi = true
                    applyMapStyle(this, mapLayer, monoDarkFilter, monoLightFilter)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    minZoomLevel = 3.0
                    maxZoomLevel = 19.5
                    isHorizontalMapRepetitionEnabled = true
                    isVerticalMapRepetitionEnabled = false
                    val initialCenter = savedCenter ?: GeoPoint(14.5995, 120.9842)
                    val initialZoom = if (savedCenter != null) savedZoom else 13.5
                    controller.setZoom(initialZoom)
                    controller.setCenter(initialCenter)
                    setOnTouchListener { _, event ->
                        if (event.action == MotionEvent.ACTION_MOVE) {
                            latestOnUserPan()
                        }
                        false
                    }
                    overlays.add(glowPolyline)
                    overlays.add(routePolyline)
                    overlays.add(startMarker)
                    overlays.add(userMarker)
                    overlays.add(replayMarker)
                    tag = arrayOf(glowPolyline, routePolyline, startMarker, userMarker, replayMarker)
                    OsmTileCacheCoordinator.registerView(this)
                    activeMapView = this
                    onResume()
                }
            },
            update = { view ->
                if (OsmTileCacheCoordinator.isClearing()) return@AndroidView
                runCatching {
                    @Suppress("UNCHECKED_CAST")
                    val handles = view.tag as? Array<Any> ?: return@runCatching
                    val glowPolyline = handles[0] as Polyline
                    val routePolyline = handles[1] as Polyline
                    val startMarker = handles[2] as Marker
                    val userMarker = handles[3] as Marker
                    val replayMarker = handles[4] as Marker

                    view.mapOrientation = mapOrientationDeg

                    if (zoomDeltaTrigger != lastHandledZoomDelta && zoomDeltaStep != 0.0) {
                        lastHandledZoomDelta = zoomDeltaTrigger
                        val nextZoom = (view.zoomLevelDouble + zoomDeltaStep).coerceIn(3.0, 19.0)
                        view.controller.setZoom(nextZoom)
                    }

                    val geoPoints = decimateRoutePoints(routePoints)
                    glowPolyline.setPoints(geoPoints)
                    routePolyline.setPoints(geoPoints)

                    if (geoPoints.isNotEmpty()) {
                        startMarker.position = geoPoints.first()
                        startMarker.isEnabled = true
                    } else {
                        startMarker.isEnabled = false
                    }

                    if (replayPoint != null && replayPoint.lat.isFinite() && replayPoint.lon.isFinite()) {
                        replayMarker.position = GeoPoint(replayPoint.lat.coerceIn(-85.0511, 85.0511), replayPoint.lon.coerceIn(-180.0, 180.0))
                        replayMarker.isEnabled = true
                    } else {
                        replayMarker.isEnabled = false
                    }

                    val focusPoint = (replayPoint ?: currentLocation)
                        ?.takeIf { it.lat.isFinite() && it.lon.isFinite() }
                        ?.let { GeoPoint(it.lat.coerceIn(-85.0511, 85.0511), it.lon.coerceIn(-180.0, 180.0)) }
                        ?: geoPoints.lastOrNull()
                    if (focusPoint != null) {
                        val endLoc = currentLocation?.takeIf { it.lat.isFinite() && it.lon.isFinite() }
                            ?.let { GeoPoint(it.lat.coerceIn(-85.0511, 85.0511), it.lon.coerceIn(-180.0, 180.0)) }
                            ?: geoPoints.lastOrNull()
                        if (endLoc != null) {
                            userMarker.position = endLoc
                            userMarker.isEnabled = true
                        } else userMarker.isEnabled = false

                        if (!hasCenteredOnce) {
                            hasCenteredOnce = true
                            if (geoPoints.size >= 2 && view.width > 0 && view.height > 0) {
                                val box = BoundingBox.fromGeoPointsSafe(geoPoints)
                                if (max(box.latitudeSpan, box.longitudeSpanWithDateLine) > 0.0004) {
                                    view.zoomToBoundingBox(box, false, (42 * view.context.resources.displayMetrics.density).toInt())
                                } else {
                                    view.controller.setZoom(17.0)
                                    view.controller.setCenter(focusPoint)
                                }
                            } else {
                                view.controller.setZoom(17.0)
                                view.controller.setCenter(focusPoint)
                            }
                        } else if (recenterTrigger != lastHandledRecenter) {
                            lastHandledRecenter = recenterTrigger
                            if (geoPoints.size >= 2 && replayPoint == null && currentLocation == null && view.width > 0 && view.height > 0) {
                                val box = BoundingBox.fromGeoPointsSafe(geoPoints)
                                if (max(box.latitudeSpan, box.longitudeSpanWithDateLine) > 0.0004) {
                                    view.zoomToBoundingBox(box, true, (42 * view.context.resources.displayMetrics.density).toInt())
                                } else {
                                    view.controller.setZoom(17.0)
                                    view.controller.animateTo(focusPoint)
                                }
                            } else {
                                if (view.zoomLevelDouble < 15.5) view.controller.setZoom(17.0)
                                view.controller.animateTo(focusPoint)
                            }
                        } else if (followUser) {
                            view.controller.animateTo(focusPoint)
                        }
                    } else {
                        userMarker.isEnabled = false
                    }

                    (view.mapCenter as? GeoPoint)?.let { c ->
                        if (c.latitude.isFinite() && c.longitude.isFinite()) savedCenter = c
                    }
                    if (view.zoomLevelDouble.isFinite()) savedZoom = view.zoomLevelDouble

                    view.invalidate()
                }
            },
            onRelease = { view ->
                runCatching {
                    (view.mapCenter as? GeoPoint)?.let { c ->
                        if (c.latitude.isFinite() && c.longitude.isFinite()) savedCenter = c
                    }
                    if (view.zoomLevelDouble.isFinite()) savedZoom = view.zoomLevelDouble
                    OsmTileCacheCoordinator.unregisterView(view)
                    if (activeMapView === view) activeMapView = null
                    view.onPause()
                    view.overlays.clear()
                    view.onDetach()
                }
            },
            modifier = modifier
        )
    }
}
