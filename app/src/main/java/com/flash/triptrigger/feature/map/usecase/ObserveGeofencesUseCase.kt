package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveGeofencesUseCase @Inject constructor(
    private val repository: GeofenceRepository
) {
    suspend operator fun invoke(): Flow<List<Geofence>> {
        return repository.observeGeofences()
    }

}