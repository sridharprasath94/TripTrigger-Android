package com.flash.triptrigger.core.location.domain.repository

import com.google.android.libraries.places.api.model.AutocompletePrediction

interface PlacesRepository {
    suspend fun searchPlaces(query: String): List<AutocompletePrediction>
}