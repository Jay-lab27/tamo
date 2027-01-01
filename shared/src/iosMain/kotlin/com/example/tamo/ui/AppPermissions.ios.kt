@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.example.tamo.ui

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import platform.AVFoundation.*
import platform.CoreLocation.*
import platform.Foundation.NSURL
import platform.Photos.*
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UserNotifications.*
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private fun checkIosSyncPermissions(notificationsGranted: Boolean): Map<AppPermission, Boolean> {
    val camStatus = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)
    val cameraGranted = camStatus == AVAuthorizationStatusAuthorized

    val photoStatus = PHPhotoLibrary.authorizationStatus()
    val galleryGranted = photoStatus == PHAuthorizationStatusAuthorized || photoStatus == PHAuthorizationStatusLimited

    val locStatus = CLLocationManager.authorizationStatus()
    val locationGranted = locStatus == kCLAuthorizationStatusAuthorizedWhenInUse ||
        locStatus == kCLAuthorizationStatusAuthorizedAlways

    return mapOf(
        AppPermission.Camera to cameraGranted,
        AppPermission.Gallery to galleryGranted,
        AppPermission.Location to locationGranted,
        AppPermission.ActivitySteps to true,
        AppPermission.Notifications to notificationsGranted
    )
}

@Composable
internal actual fun rememberAppPermissionController(): AppPermissionController {
    val lifecycleOwner = LocalLifecycleOwner.current
    val locationManager = remember { CLLocationManager() }
    var notificationsGranted by remember { mutableStateOf(false) }
    var grantedMap by remember { mutableStateOf(checkIosSyncPermissions(false)) }

    fun refreshAll() {
        grantedMap = checkIosSyncPermissions(notificationsGranted)
        UNUserNotificationCenter.currentNotificationCenter().getNotificationSettingsWithCompletionHandler { settings ->
            val allowed = settings != null && (
                settings.authorizationStatus == UNAuthorizationStatusAuthorized ||
                    settings.authorizationStatus == UNAuthorizationStatusProvisional
                )
            dispatch_async(dispatch_get_main_queue()) {
                notificationsGranted = allowed
                grantedMap = checkIosSyncPermissions(allowed)
            }
        }
    }

    fun openSettings() {
        NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { url ->
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        }
    }

    LaunchedEffect(Unit) { refreshAll() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshAll()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestSingle(permission: AppPermission) {
        when (permission) {
            AppPermission.Camera -> {
                val st = AVCaptureDevice.authorizationStatusForMediaType(AVMediaTypeVideo)
                if (st == AVAuthorizationStatusNotDetermined) {
                    AVCaptureDevice.requestAccessForMediaType(AVMediaTypeVideo) {
                        dispatch_async(dispatch_get_main_queue()) { refreshAll() }
                    }
                } else if (st != AVAuthorizationStatusAuthorized) {
                    openSettings()
                }
            }
            AppPermission.Gallery -> {
                val st = PHPhotoLibrary.authorizationStatus()
                if (st == PHAuthorizationStatusNotDetermined) {
                    PHPhotoLibrary.requestAuthorization {
                        dispatch_async(dispatch_get_main_queue()) { refreshAll() }
                    }
                } else if (st != PHAuthorizationStatusAuthorized && st != PHAuthorizationStatusLimited) {
                    openSettings()
                }
            }
            AppPermission.Location -> {
                val st = CLLocationManager.authorizationStatus()
                if (st == kCLAuthorizationStatusNotDetermined) {
                    locationManager.requestWhenInUseAuthorization()
                } else if (st != kCLAuthorizationStatusAuthorizedWhenInUse && st != kCLAuthorizationStatusAuthorizedAlways) {
                    openSettings()
                }
            }
            AppPermission.ActivitySteps -> refreshAll()
            AppPermission.Notifications -> {
                UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
                    UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
                ) { _, _ ->
                    dispatch_async(dispatch_get_main_queue()) { refreshAll() }
                }
            }
        }
    }

    return remember(grantedMap) {
        object : AppPermissionController {
            override val supported: Boolean = true
            override val granted: Map<AppPermission, Boolean> = grantedMap

            override fun request(permission: AppPermission) = requestSingle(permission)

            override fun requestAll() {
                AppPermission.entries
                    .filter { !isGranted(it) }
                    .forEach { requestSingle(it) }
            }

            override fun openAppSettings() = openSettings()
            override fun refresh() = refreshAll()
        }
    }
}
