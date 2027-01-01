package com.example.tamo.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

internal fun androidGalleryRequestPermissions(): Array<String> = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES,
        Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
    )
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
        Manifest.permission.READ_MEDIA_IMAGES
    )
    else -> arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE
    )
}

internal fun hasAndroidGalleryPermission(context: Context): Boolean = when {
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE ->
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
    else ->
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
}

private fun androidPermissionsFor(permission: AppPermission): Array<String> = when (permission) {
    AppPermission.Camera -> arrayOf(Manifest.permission.CAMERA)
    AppPermission.Gallery -> androidGalleryRequestPermissions()
    AppPermission.Location -> arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )
    AppPermission.ActivitySteps -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        arrayOf(Manifest.permission.ACTIVITY_RECOGNITION)
    } else emptyArray()
    AppPermission.Notifications -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(Manifest.permission.POST_NOTIFICATIONS)
    } else emptyArray()
}

private fun checkAndroidPermissionMap(context: Context): Map<AppPermission, Boolean> {
    val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    val galleryGranted = hasAndroidGalleryPermission(context)
    val locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val stepsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
    val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return mapOf(
        AppPermission.Camera to cameraGranted,
        AppPermission.Gallery to galleryGranted,
        AppPermission.Location to locationGranted,
        AppPermission.ActivitySteps to stepsGranted,
        AppPermission.Notifications to notifGranted
    )
}

@Composable
internal actual fun rememberAppPermissionController(): AppPermissionController {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current

    var grantedMap by remember { mutableStateOf(checkAndroidPermissionMap(appContext)) }
    val requestedOnce = remember { mutableStateMapOf<AppPermission, Boolean>() }

    fun syncStatuses() {
        grantedMap = checkAndroidPermissionMap(appContext)
        AndroidLocationSession.refreshPermission(appContext)
    }

    fun openSettings() {
        runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", appContext.packageName, null)
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        }
    }

    DisposableEffect(lifecycleOwner, appContext) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) syncStatuses()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val multiLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        syncStatuses()
    }

    return remember(grantedMap, context) {
        object : AppPermissionController {
            override val supported: Boolean = true
            override val granted: Map<AppPermission, Boolean> = grantedMap

            override fun request(permission: AppPermission) {
                if (isGranted(permission)) return
                val needed = androidPermissionsFor(permission)
                if (needed.isEmpty()) {
                    syncStatuses()
                    return
                }
                val activity = context.findActivity()
                val alreadyAsked = requestedOnce[permission] == true
                val canShowRationale = activity != null && needed.any {
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
                }
                if (alreadyAsked && !canShowRationale) {
                    openSettings()
                    return
                }
                requestedOnce[permission] = true
                runCatching { multiLauncher.launch(needed) }
                    .onFailure { openSettings() }
            }

            override fun requestAll() {
                val missingPermissions = AppPermission.entries.filter { !isGranted(it) }
                if (missingPermissions.isEmpty()) return
                val allNeeded = missingPermissions.flatMap { androidPermissionsFor(it).toList() }.distinct().toTypedArray()
                if (allNeeded.isEmpty()) {
                    syncStatuses()
                    return
                }
                val activity = context.findActivity()
                val allPreviouslyAsked = missingPermissions.all { requestedOnce[it] == true }
                val anyCanShowRationale = activity != null && allNeeded.any {
                    ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
                }
                if (allPreviouslyAsked && !anyCanShowRationale) {
                    openSettings()
                    return
                }
                missingPermissions.forEach { requestedOnce[it] = true }
                runCatching { multiLauncher.launch(allNeeded) }
                    .onFailure { openSettings() }
            }

            override fun openAppSettings() = openSettings()
            override fun refresh() = syncStatuses()
        }
    }
}
