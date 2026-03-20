package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import jakarta.inject.Inject

class GetGeofencesUseCase @Inject constructor (
    private val repository: GeofenceRepository
) {
    suspend operator fun invoke(): List<Geofence> {
        return repository.getGeofences()
    }
}