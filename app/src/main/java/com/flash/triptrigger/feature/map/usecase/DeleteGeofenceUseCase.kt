package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import jakarta.inject.Inject

class DeleteGeofenceUseCase @Inject constructor(
    private val repository: GeofenceRepository
) {
    suspend operator fun invoke(id: String) {
        repository.deleteGeofence(id)
    }
}