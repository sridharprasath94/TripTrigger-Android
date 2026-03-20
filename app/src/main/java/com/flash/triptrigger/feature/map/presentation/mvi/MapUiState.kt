package com.flash.triptrigger.feature.map.presentation.mvi

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.google.android.gms.maps.model.LatLng

enum class SelectionMode {
    NONE,
    START,
    DESTINATION
}

data class MapUiState(
    val isLoading: Boolean = false,
    val userLocation: LatLng? = null,
    val routePoints: List<LatLng> = emptyList(),
    val geofences: List<Geofence> = emptyList(),
    val selectionMode: SelectionMode = SelectionMode.NONE,
    val startPoint: LatLng? = null,
    val endPoint: LatLng? = null
)