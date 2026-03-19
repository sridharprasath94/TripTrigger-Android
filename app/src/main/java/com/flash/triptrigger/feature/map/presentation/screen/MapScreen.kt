package com.flash.triptrigger.feature.map.presentation.screen

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.flash.triptrigger.feature.map.presentation.MapViewModel
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {

    val state by viewModel.state.collectAsStateWithLifecycle()
    val cameraPositionState = rememberCameraPositionState()
    var isInitialCameraMoveDone by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var hasLocationPermission by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
    }

    HandleLocationPermission(
        context = context,
        launcher = launcher,
        onResult = { hasLocationPermission = it }
    )

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {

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

            launch {
                viewModel.uiEvents.collect { event ->
                    when (event) {
                        is MapUiEvent.GeofenceEntered -> {
                            snackbarHostState.showSnackbar(
                                "Entered geofence ${event.geofenceId}"
                            )
                        }
                    }
                }
            }
        }
    }

    // Trigger initial load
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.processIntent(MapIntent.OnLoadMap)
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

            Text(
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

        GoogleMap(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = hasLocationPermission
            ),
            onMapClick = { latLng: LatLng ->
                viewModel.processIntent(
                    MapIntent.OnMapClick(
                        lat = latLng.latitude,
                        lng = latLng.longitude
                    )
                )
                scope.launch {
                    val currentZoom = cameraPositionState.position.zoom

                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(latLng, currentZoom)
                    )
                }
            }
        ) {
            state.userLocation?.let { location ->

                Marker(
                    state = MarkerState(position = location),
                    title = "You",
                    snippet = "Current Location"
                )

                Circle(
                    center = location,
                    radius = 30.0,
                    fillColor = Color.Blue.copy(alpha = 0.3f),
                    strokeColor = Color.Blue,
                    strokeWidth = 2f
                )
            }
            state.geofences.forEach { geofence ->

                val position = LatLng(geofence.lat, geofence.lng)

                Marker(
                    state = MarkerState(position = position),
                    title = "Geofence",
                    onClick = {
                        viewModel.processIntent(
                            MapIntent.OnRemoveGeofence(geofence.id)
                        )
                        true
                    }
                )

                Circle(
                    center = position,
                    radius = geofence.radius.toDouble(),
                    fillColor = Color.Blue.copy(alpha = 0.2f),
                    strokeColor = Color.Blue,
                    strokeWidth = 2f
                )
            }
        }
    }
}

@Composable
private fun HandleLocationPermission(
    context: Context,
    launcher: androidx.activity.result.ActivityResultLauncher<String>,
    onResult: (Boolean) -> Unit
) {
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        onResult(granted)

        if (!granted) {
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }
}