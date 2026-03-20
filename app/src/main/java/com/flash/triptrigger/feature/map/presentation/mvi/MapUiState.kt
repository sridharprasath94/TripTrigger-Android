package com.flash.triptrigger.feature.map.presentation.mvi

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.google.android.gms.maps.model.LatLng

data class MapUiState(
    val isLoading: Boolean = false,
    val userLocation: LatLng? = null,
    val geofences: List<Geofence> = emptyList()
)