package com.flash.triptrigger.feature.map.domain.usecase

import com.flash.triptrigger.feature.map.domain.model.Geofence
import com.flash.triptrigger.feature.map.domain.repository.MapRepository
import jakarta.inject.Inject

class DeleteGeofenceUseCase @Inject constructor(
    private val repository: MapRepository
) {
    suspend operator fun invoke(id: String) {
        repository.deleteGeofence(id)
    }
}