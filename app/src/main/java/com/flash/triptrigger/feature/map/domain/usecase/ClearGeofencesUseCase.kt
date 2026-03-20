package com.flash.triptrigger.feature.map.domain.usecase

import com.flash.triptrigger.feature.map.domain.repository.MapRepository
import jakarta.inject.Inject

class ClearGeofencesUseCase @Inject constructor(
    private val repository: MapRepository
) {
    suspend operator fun invoke() {
        repository.clearGeofences()
    }
}