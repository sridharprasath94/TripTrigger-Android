package com.flash.triptrigger.feature.map.utils

import android.location.Location
import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.google.android.gms.maps.model.LatLng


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
)

fun MapUiState.clearDestinationSearch() = copy(
    destinationSearchResults = emptyList(),
)

fun Location.toLatLng() = LatLng(latitude, longitude)