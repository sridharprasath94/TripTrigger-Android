package com.flash.triptrigger.feature.map.presentation.sideeffects

import android.content.Intent
import androidx.compose.ui.platform.LocalContext

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarHostState
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import com.flash.triptrigger.core.background.GeofenceWorkScheduler
import com.flash.triptrigger.core.location.service.TrackingService
import kotlinx.coroutines.launch
import com.flash.triptrigger.feature.map.presentation.MapViewModel
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import com.flash.triptrigger.core.notification.NotificationHelper

@Composable
fun HandleMapSideEffects(
    viewModel: MapViewModel,
    snackbarHostState: SnackbarHostState,
    notificationHelper: NotificationHelper,
    hasNotificationPermission: () -> Boolean,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {

            // Error events
            launch {
                viewModel.errorEvents.collect { error ->
                    val message = when (error) {
                        MapUiError.PermissionDenied -> "Location permission denied"
                        MapUiError.LocationUnavailable -> "Location unavailable"
                        is MapUiError.Generic -> error.message
                    }
                    snackbarHostState.showSnackbar(message)
                }
            }

            // UI events
            launch {
                viewModel.uiEvents.collect { event ->
                    when (event) {
                        is MapUiEvent.GeofenceEntered -> {
                            val message = "Map screen : Entered geofence ${event.geofenceId}"

                            // Snackbar
                            snackbarHostState.showSnackbar(message)

                            if (hasNotificationPermission()) {
                                // System Notification
                                notificationHelper.showGeofenceNotification(message)
                            }
                        }

                        is MapUiEvent.StopGeofenceWorker -> {
                            GeofenceWorkScheduler.stop(context)
                        }

                        is MapUiEvent.StartTracking -> {
                            // Ensure fresh start
                            context.stopService(Intent(context, TrackingService::class.java))
                            ContextCompat.startForegroundService(
                                context,
                                Intent(context, TrackingService::class.java)
                            )
                        }

                        is MapUiEvent.StopTracking -> {
                            context.stopService(
                                Intent(context, TrackingService::class.java)
                            )
                        }
                    }
                }
            }
        }
    }
}