package com.flash.triptrigger.feature.map.presentation.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat

@Composable
fun HandlePermissions(
    context: Context,
    onLocationResult: (Boolean) -> Unit,
    onNotificationResult: (Boolean) -> Unit,
) {

    var locationGranted by rememberSaveable { mutableStateOf(false) }
    var notificationGranted by rememberSaveable { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationGranted = granted
        onLocationResult(granted)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
        onNotificationResult(granted)
    }

    LaunchedEffect(Unit) {

        // LOCATION
        val hasLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        locationGranted = hasLocation
        onLocationResult(hasLocation)

        if (!hasLocation) {
            locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        // NOTIFICATION (Android 13+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val hasNotification = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            notificationGranted = hasNotification
            onNotificationResult(hasNotification)

            if (!hasNotification) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }

        } else {
            notificationGranted = true
            onNotificationResult(true)
        }
    }
}