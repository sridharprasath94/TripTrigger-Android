package com.flash.triptrigger.feature.map.presentation.mvi

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.feature.map.presentation.SearchType
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction

data class MapUiState(
    val isLoading: Boolean = false,
    val userLocation: LatLng? = null,
    val geofences: List<Geofence> = emptyList(),
    val startLocation: LatLng? = null,
    val destinationLocation: LatLng? = null,
    val routePoints: List<LatLng> = emptyList(),
    val startQuery: String = "",
    val destinationQuery: String = "",
    val startSearchResults: List<AutocompletePrediction> = emptyList(),
    val destinationSearchResults: List<AutocompletePrediction> = emptyList(),
    val activeSearchType: SearchType? = null
)