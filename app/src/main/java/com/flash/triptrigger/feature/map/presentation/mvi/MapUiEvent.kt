package com.flash.triptrigger.feature.map.presentation.mvi

sealed class MapUiEvent {
    data class GeofenceEntered(val geofenceId: String) : MapUiEvent()
    object StopGeofenceWorker :  MapUiEvent()
    object StartTracking : MapUiEvent()
    object StopTracking : MapUiEvent()

}