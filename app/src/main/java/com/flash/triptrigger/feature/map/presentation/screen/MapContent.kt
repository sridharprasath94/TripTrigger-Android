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

        if (!isNavigationMode) {
            // User location marker (optional if you want custom one)
            state.userLocation?.let { location ->
                MarkerComposable(
                    location = location,
                    title = "You",
                )
            }
        }

        // Start location marker
        if (state.startLocation != state.userLocation) {
            state.startLocation?.let { location ->
                MarkerComposable(
                    location = location,
                    title = "Start",
                    hue = BitmapDescriptorFactory.HUE_GREEN
                )
            }

        }

        // Destination location marker
        state.destinationLocation?.let { location ->
            MarkerComposable(
                location = location,
                title = "Destination",
                hue = BitmapDescriptorFactory.HUE_YELLOW
            )
        }

        // Geofence markers
        state.geofences.forEach { geofence ->

            val position = LatLng(geofence.lat, geofence.lng)

            MarkerComposable(
                location = position,
                title = "Geofence",
                hue = BitmapDescriptorFactory.HUE_ORANGE,
                circleRadius = geofence.radius.toDouble(),
                circleFillColor = Color.Blue.copy(alpha = 0.2f),
                onClick = { onRemoveGeofence(geofence.id) }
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
            MarkerComposable(
                location = startPoint,
                title = "Route Start",
                hue = BitmapDescriptorFactory.HUE_GREEN
            )
        }

        // 🔵 Destination circle at end of route
        state.routePoints.lastOrNull()?.let { endPoint ->
            MarkerComposable(
                location = endPoint,
                title = "Destination",
                hue = BitmapDescriptorFactory.HUE_YELLOW
            )
        }
    }
}

@Composable
fun MarkerComposable(
    location: LatLng,
    title: String,
    hue: Float = BitmapDescriptorFactory.HUE_RED,
    showCircle: Boolean = true,
    circleRadius: Double = 30.0,
    circleFillColor: Color = Color.Blue.copy(alpha = 0.3f),
    circleStrokeColor: Color = Color.Blue,
    circleStrokeWidth: Float = 2f,
    onClick: (() -> Unit)? = null
) {
    val markerState = remember(location) { MarkerState(position = location) }

    Marker(
        state = markerState,
        title = title,
        icon = BitmapDescriptorFactory.defaultMarker(hue),
        onClick = {
            onClick?.invoke()
            onClick != null
        }
    )

    if (showCircle) {
        Circle(
            center = location,
            radius = circleRadius,
            fillColor = circleFillColor,
            strokeColor = circleStrokeColor,
            strokeWidth = circleStrokeWidth
        )
    }
}

@Composable
@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
fun MarkerComposablePreview() {
    val cameraPositionState = remember { CameraPositionState() }
    GoogleMap(
        modifier = Modifier,
        cameraPositionState = cameraPositionState,
    ) {
        MarkerComposable(
            location = LatLng(51.5074, -0.1278),
            title = "Preview Marker",
            hue = BitmapDescriptorFactory.HUE_GREEN
        )
    }
}