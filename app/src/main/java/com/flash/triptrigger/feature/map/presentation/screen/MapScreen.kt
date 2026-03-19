package com.flash.triptrigger.feature.map.presentation.screen

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flash.triptrigger.feature.map.presentation.MapViewModel
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.google.android.gms.location.LocationServices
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

    val state by viewModel.state.collectAsState()
    val cameraPositionState = rememberCameraPositionState()
    val scope = rememberCoroutineScope()
    var hasLocationPermission by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        hasLocationPermission = granted

        if (!granted) {
            launcher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (!hasLocationPermission) return@LaunchedEffect

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    location?.let {
                        scope.launch {
                            val currentLatLng = LatLng(it.latitude, it.longitude)
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(currentLatLng, 14f)
                            )
                        }
                    }
                }
                .addOnFailureListener {
                    Log.e("MapScreen", "Failed to get current location", it)
                }
        } catch (e: Exception) {
            Log.e("MapScreen", "Failed to get current location", e)
        }
    }

    // Trigger initial load
    LaunchedEffect(Unit) {
        viewModel.processIntent(MapIntent.OnLoadMap)
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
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
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(latLng, 14f)
                )
            }
        }
    ) {
        Log.d("MapScreen", "${state.geofences.count()}")
        state.geofences.forEach { geofence ->

            val position = LatLng(geofence.lat, geofence.lng)

            // Marker
            Marker(
                state = MarkerState(position = position),
                title = "Geofence"
            )

            // Circle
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