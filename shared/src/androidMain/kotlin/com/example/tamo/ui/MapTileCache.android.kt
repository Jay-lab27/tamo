package com.example.tamo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal actual fun rememberMapTileCacheController(): MapTileCacheController {
    val context = LocalContext.current.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentState by remember { mutableStateOf(OsmTileCacheCoordinator.stateFlow.value) }

    remember(context) {
        OsmTileCacheCoordinator.refreshStats(context)
        true
    }

    LaunchedEffect(context) {
        OsmTileCacheCoordinator.stateFlow.collect { latest ->
            currentState = latest
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                OsmTileCacheCoordinator.refreshStats(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    return remember(context, currentState) {
        object : MapTileCacheController {
            override val state: MapTileCacheState = currentState
            override fun refreshStats() = OsmTileCacheCoordinator.refreshStats(context)
            override suspend fun clearCacheIfOnline(): MapCacheClearResult =
                OsmTileCacheCoordinator.clearCacheWhenOnline(context)
        }
    }
}
