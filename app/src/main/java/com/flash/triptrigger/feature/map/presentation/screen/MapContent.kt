package com.flash.triptrigger.feature.map.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.google.android.gms.maps.model.BitmapDescriptorFactory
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
    hasLocationPermission: Boolean,
    isNavigationMode: Boolean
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
                title = if (isNavigationMode) "Driving" else "You",
                icon = if (isNavigationMode) {
                    BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                } else {
                    BitmapDescriptorFactory.defaultMarker()
                }
            )
            Circle(
                center = location,
                radius = 30.0,
                fillColor = Color.Blue.copy(alpha = 0.3f),
                strokeColor = Color.Blue,
                strokeWidth = 2f
            )
        }

        // Start location marker
        if (state.startLocation != state.userLocation) {
            state.startLocation?.let { location ->
                Marker(
                    state = MarkerState(position = location),
                    title = "Start",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                )
                Circle(
                    center = location,
                    radius = 30.0,
                    fillColor = Color.Blue.copy(alpha = 0.3f),
                    strokeColor = Color.Blue,
                    strokeWidth = 2f
                )
            }

        }

        // Destination location marker
        state.destinationLocation?.let { location ->
            Marker(
                state = MarkerState(position = location),
                title = "Destination",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW)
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
                color = Color.Red,
                width = 8f
            )
        }

        // 🔵 Start marker at beginning of route
        state.routePoints.firstOrNull()?.let { startPoint ->
            val startMarkerState = remember(startPoint) { MarkerState(position = startPoint) }

            Marker(
                state = startMarkerState,
                title = "Route Start",
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
            )
        }

        // 🔵 Destination circle at end of route
        state.routePoints.lastOrNull()?.let { endPoint ->
            val endMarkerState = remember(endPoint) { MarkerState(position = endPoint) }

            Circle(
                center = endPoint,
                radius = 120.0,
                fillColor = Color(0x332196F3),
                strokeColor = Color(0xFF2196F3),
                strokeWidth = 3f
            )

            Marker(
                state = endMarkerState,
                title = "Destination"
            )
        }
    }
}