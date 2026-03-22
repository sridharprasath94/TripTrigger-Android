package com.flash.triptrigger.feature.map.presentation.sideeffects

import android.content.Intent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.flash.triptrigger.core.background.GeofenceWorkScheduler
import com.flash.triptrigger.core.location.service.TrackingService
import com.flash.triptrigger.feature.map.presentation.MapViewModel
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun HandleMapSideEffects(
    viewModel: MapViewModel,
    snackbarHostState: SnackbarHostState,
    hasNotificationPermission: () -> Boolean,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {

            // Error events
            launch {
                viewModel.errorEvents.collectLatest { error ->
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
                viewModel.uiEvents.collectLatest { event ->
                    when (event) {
                        is MapUiEvent.GeofenceEntered -> {
                            val message = "Map screen : Entered geofence ${event.geofenceId}"

                            // Snackbar
                            snackbarHostState.showSnackbar(message)

                            if (hasNotificationPermission()) {
                                val intent = Intent(context, TrackingService::class.java)
                                ContextCompat.startForegroundService(context, intent)
                            } else {
                                snackbarHostState.showSnackbar("Enable notifications for tracking")
                            }
                        }

                        is MapUiEvent.StopGeofenceWorker -> {
                            GeofenceWorkScheduler.stop(context)
                        }

                        is MapUiEvent.StartTracking -> {
                            val intent = Intent(context, TrackingService::class.java)
                            ContextCompat.startForegroundService(context, intent)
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