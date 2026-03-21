package com.flash.triptrigger.feature.map.utils

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update


fun LatLng.toGeofence(
    radius: Float = 200f
): Geofence {
    return Geofence(
        id = System.currentTimeMillis().toString(),
        lat = this.latitude,
        lng = this.longitude,
        radius = radius
    )
}

fun MapUiState.clearStartSearch() = copy(
    startSearchResults = emptyList(),
    startQuery = ""
)

fun MapUiState.clearDestinationSearch() = copy(
    destinationSearchResults = emptyList(),
    destinationQuery = ""
)

inline fun MutableStateFlow<MapUiState>.updateState(
    crossinline block: (MapUiState) -> MapUiState
) {
    this.update { current -> block(current) }
}