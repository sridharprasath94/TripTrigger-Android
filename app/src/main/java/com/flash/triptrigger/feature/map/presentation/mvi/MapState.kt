package com.flash.triptrigger.feature.map.presentation.mvi

import com.flash.triptrigger.feature.map.domain.model.Geofence

data class MapState(
    val isLoading: Boolean = false,
    val geofences: List<Geofence> = emptyList()
)