package com.flash.triptrigger.feature.map.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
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

sealed class MarkerUiState {
    data object None : MarkerUiState()
    data class UserOnly(val user: LatLng) : MarkerUiState()
    data class StartOnly(val start: LatLng) : MarkerUiState()
    data class DestinationOnly(val destination: LatLng) : MarkerUiState()
    data class StartAndDestination(val start: LatLng, val destination: LatLng, val isNavigation: Boolean) : MarkerUiState()
}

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

        // Resolve marker state (mutually exclusive, max 2 markers)
        val user = state.userLocation
        val start = state.startLocation
        val destination = state.destinationLocation

        val markerState: MarkerUiState = when {
            isNavigationMode && user != null && destination != null -> {
                // Use user location as moving start marker during navigation
                MarkerUiState.StartAndDestination(user, destination, true)
            }
            start != null && destination != null -> {
                MarkerUiState.StartAndDestination(start, destination, false)
            }
            start != null -> {
                MarkerUiState.StartOnly(start)
            }
            destination != null -> {
                MarkerUiState.DestinationOnly(destination)
            }
            user != null -> {
                MarkerUiState.UserOnly(user)
            }
            else -> MarkerUiState.None
        }

        // Render markers
        when (markerState) {
            is MarkerUiState.StartAndDestination -> {
                MarkerComposable(
                    location = markerState.start,
                    title = "Start",
                    hue = BitmapDescriptorFactory.HUE_GREEN
                )

                MarkerComposable(
                    location = markerState.destination,
                    title = "Destination",
                    hue = if (markerState.isNavigation) BitmapDescriptorFactory.HUE_RED else BitmapDescriptorFactory.HUE_ORANGE
                )
            }

            is MarkerUiState.StartOnly -> {
                MarkerComposable(
                    location = markerState.start,
                    title = "Start",
                    hue = BitmapDescriptorFactory.HUE_GREEN
                )
            }

            is MarkerUiState.DestinationOnly -> {
                MarkerComposable(
                    location = markerState.destination,
                    title = "Destination",
                    hue = BitmapDescriptorFactory.HUE_ORANGE
                )
            }

            is MarkerUiState.UserOnly -> {
                MarkerComposable(
                    location = markerState.user,
                    title = "You",
                    hue = BitmapDescriptorFactory.HUE_RED
                )
            }

            MarkerUiState.None -> Unit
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
@Preview(showBackground = true)
fun MarkerComposablePreview() {
    val cameraPositionState = com.google.maps.android.compose.rememberCameraPositionState {
        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(
            LatLng(51.5074, -0.1278),
            12f
        )
    }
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