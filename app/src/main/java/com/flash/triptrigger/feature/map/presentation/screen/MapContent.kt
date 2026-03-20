package com.flash.triptrigger.feature.map.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline

@Composable
fun MapContent(
    modifier: Modifier = Modifier,
    state: MapUiState,
    cameraPositionState: CameraPositionState,
    onMapClick: (LatLng) -> Unit,
    onRemoveGeofence: (String) -> Unit,
    hasLocationPermission: Boolean
) {

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        onMapClick = onMapClick,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission
        ),
        uiSettings = MapUiSettings(
            myLocationButtonEnabled = hasLocationPermission
        )
    ) {

        // User location marker (optional if you want custom one)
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

        // Geofence markers
        state.geofences.forEach { geofence ->

            val position = LatLng(geofence.lat, geofence.lng)

            Marker(
                state = MarkerState(position = position),
                title = "Geofence",
                onClick = {
                    onRemoveGeofence(geofence.id)
                    true
                }
            )

            // Circle (visual radius)
            Circle(
                center = position,
                radius = geofence.radius.toDouble(),
                fillColor = Color.Blue.copy(alpha = 0.2f),
                strokeColor = Color.Blue,
                strokeWidth = 2f
            )
        }

        if (state.routePoints.isNotEmpty()) {
            Polyline(
                points = state.routePoints,
                color = Color.Green,
                width = 8f
            )
        }
    }
}