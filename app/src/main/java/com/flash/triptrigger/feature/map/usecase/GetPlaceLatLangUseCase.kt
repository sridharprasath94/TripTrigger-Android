package com.flash.triptrigger.feature.map.usecase

import com.google.android.gms.maps.model.LatLng
import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import javax.inject.Inject

class GetPlaceLatLngUseCase @Inject constructor(
    private val placesRepository: PlacesRepository
) {
    suspend operator fun invoke(placeId: String): LatLng? {
        return placesRepository.getPlaceLatLng(placeId)
    }
}