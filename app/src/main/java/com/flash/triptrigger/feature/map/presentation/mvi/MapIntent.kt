package com.flash.triptrigger.feature.map.presentation.mvi

sealed class MapIntent {

    data class OnMapClick(
        val lat: Double,
        val lng: Double
    ) : MapIntent()

    object OnLoadMap : MapIntent()

    data class OnSearchRoute(val start: String, val end: String) : MapIntent()

    object OnSelectStartPoint : MapIntent()

    object OnSelectDestinationPoint : MapIntent()

    data class OnRemoveGeofence(val id: String) : MapIntent()
}