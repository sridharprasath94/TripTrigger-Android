package com.flash.triptrigger.core.location.domain.repository

import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction

interface PlacesRepository {
    suspend fun searchPlaces(query: String): List<AutocompletePrediction>
    suspend fun getPlaceLatLng(placeId: String): LatLng?
}