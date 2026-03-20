package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import jakarta.inject.Inject

class ClearGeofencesUseCase @Inject constructor(
    private val repository: GeofenceRepository
) {
    suspend operator fun invoke() {
        repository.clearGeofences()
    }
}