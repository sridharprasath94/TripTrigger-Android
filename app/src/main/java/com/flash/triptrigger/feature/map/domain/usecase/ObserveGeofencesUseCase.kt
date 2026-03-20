package com.flash.triptrigger.feature.map.domain.usecase

import com.flash.triptrigger.feature.map.domain.model.Geofence
import com.flash.triptrigger.feature.map.domain.repository.MapRepository
import jakarta.inject.Inject
import kotlinx.coroutines.flow.Flow

class ObserveGeofencesUseCase @Inject constructor(
    private val repository: MapRepository
) {
    suspend operator fun invoke(): Flow<List<Geofence>> {
        return repository.observeGeofences()
    }

}