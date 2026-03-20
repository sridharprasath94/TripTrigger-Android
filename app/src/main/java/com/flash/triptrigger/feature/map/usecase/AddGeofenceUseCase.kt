package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import jakarta.inject.Inject

class AddGeofenceUseCase @Inject constructor(
    private val repository: GeofenceRepository
) {
    suspend operator fun invoke(geofence: Geofence) {
        repository.addGeofence(geofence)
    }
}