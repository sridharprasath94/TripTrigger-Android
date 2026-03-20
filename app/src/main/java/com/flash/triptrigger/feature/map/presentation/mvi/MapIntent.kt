package com.flash.triptrigger.feature.map.presentation.mvi

import com.google.android.gms.maps.model.LatLng

sealed class MapIntent {

    data class OnMapClick(
        val lat: Double,
        val lng: Double
    ) : MapIntent()

    object OnLoadMap : MapIntent()

    data class OnSearchRoute(val start: String, val end: String) : MapIntent()

    data class OnStartSelected(val latLng: LatLng) : MapIntent()

    data class OnDestinationSelected(val latLng: LatLng) : MapIntent()

    object OnSelectStartPoint : MapIntent()

    object OnSelectDestinationPoint : MapIntent()

    data class OnRemoveGeofence(val id: String) : MapIntent()
}