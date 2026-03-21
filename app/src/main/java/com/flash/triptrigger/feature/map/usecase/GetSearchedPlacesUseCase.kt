package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import com.google.android.libraries.places.api.model.AutocompletePrediction
import javax.inject.Inject

class GetSearchedPlacesUseCase @Inject constructor(
    private val placesRepository: PlacesRepository
) {
    suspend operator fun invoke(query: String): List<AutocompletePrediction> {
        return placesRepository.searchPlaces(query)
    }
}