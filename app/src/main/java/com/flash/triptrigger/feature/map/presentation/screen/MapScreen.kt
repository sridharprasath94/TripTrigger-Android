package com.flash.triptrigger.feature.map.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flash.triptrigger.core.background.GeofenceWorkScheduler
import com.flash.triptrigger.core.notification.NotificationHelper
import com.flash.triptrigger.feature.map.presentation.MapViewModel
import com.flash.triptrigger.feature.map.presentation.components.SearchBar
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.permission.HandlePermissions
import com.flash.triptrigger.feature.map.presentation.sideeffects.HandleMapSideEffects
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {

    val state by viewModel.state.collectAsStateWithLifecycle()
    val cameraPositionState = rememberCameraPositionState()
    var isInitialCameraMoveDone by rememberSaveable { mutableStateOf(false) }
    var hasLocationPermission by rememberSaveable { mutableStateOf(false) }
    var hasNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationHelper = remember { NotificationHelper(context) }

    HandlePermissions(
        context = context,
        onLocationResult = { hasLocationPermission = it },
        onNotificationResult = { hasNotificationPermission = it }
    )

    HandleMapSideEffects(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        notificationHelper = notificationHelper,
        hasNotificationPermission = { hasNotificationPermission }
    )

    // Trigger initial load
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.processIntent(MapIntent.OnLoadMap)
            GeofenceWorkScheduler.start(context)
        }
    }

    val userLocation = state.userLocation

    LaunchedEffect(userLocation) {
        if (!isInitialCameraMoveDone && userLocation != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(userLocation, 14f)
            )
            isInitialCameraMoveDone = true
        }
    }

    if (!hasLocationPermission) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            }
        ) { paddingValues ->

            androidx.compose.material3.Text(
                text = "Location permission is required to use this feature",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
        return
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { paddingValues ->

        Column(modifier = Modifier.fillMaxSize()) {

            // 🔍 Search Container (floating style)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Column(modifier = Modifier.padding(12.dp)) {

                    SearchBar(
                        hint = "Start location",
                        onPlaceSelected = { latLng ->
                            viewModel.processIntent(MapIntent.OnStartLocationSelected(latLng))
                            viewModel.processIntent(MapIntent.OnFetchRoute)
                        }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SearchBar(
                        hint = "Destination",
                        onPlaceSelected = { latLng ->
                            viewModel.processIntent(MapIntent.OnDestinationLocationSelected(latLng))
                            viewModel.processIntent(MapIntent.OnFetchRoute)
                        }
                    )
                }
            }

            // 🗺️ Map fills remaining space
            MapContent(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(paddingValues),
                state = state,
                cameraPositionState = cameraPositionState,
                hasLocationPermission = hasLocationPermission,
                onMapClick = { latLng ->
                    viewModel.processIntent(MapIntent.OnMapClick(latLng))
                },
                onRemoveGeofence = { id ->
                    viewModel.processIntent(MapIntent.OnRemoveGeofence(id))
                }
            )
        }

    }
}