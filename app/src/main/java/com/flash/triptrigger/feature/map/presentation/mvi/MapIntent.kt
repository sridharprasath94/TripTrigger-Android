package com.flash.triptrigger.feature.map.presentation.mvi

import com.flash.triptrigger.feature.map.presentation.SearchType
import com.google.android.gms.maps.model.LatLng


sealed class MapIntent {
    object OnLoadMap : MapIntent()
    // 🗺️ Map interaction
    data class OnMapClick(val latLng: LatLng) : MapIntent()

    // 🔍 Search input
    data class OnSearchQueryChanged(val query: String, val searchType: SearchType) : MapIntent()

    // 📍 Selecting locations
    object OnCurrentLocationIconSelected : MapIntent()
    data class OnStartLocationSelected(val latLng: LatLng) : MapIntent()
    data class OnDestinationLocationSelected(val latLng: LatLng) : MapIntent()

    // 📍 Fetch place details (from placeId)
    data class OnFetchPlaceForStart(val placeId: String, val name: String) : MapIntent()
    data class OnFetchPlaceForDestination(val placeId: String, val name: String) : MapIntent()
    // 🧭 Route
    object OnFetchRoute : MapIntent()
    object OnClearRoute : MapIntent()

    // 📌 Geofence
    data class OnAddGeofence(val latLng: LatLng) : MapIntent()
    data class OnRemoveGeofence(val id: String) : MapIntent()


    // 🚀 Tracking
    object OnStartTracking : MapIntent()
    object OnStopTracking : MapIntent()
}