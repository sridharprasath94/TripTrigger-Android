package com.flash.triptrigger.core.location.domain.repository

import com.flash.triptrigger.core.location.domain.model.Geofence
import kotlinx.coroutines.flow.Flow

interface GeofenceRepository {
    fun observeGeofences(): Flow<List<Geofence>>
    suspend fun addGeofence(geofence: Geofence)
    suspend fun getGeofences(): List<Geofence>
    suspend fun deleteGeofence(id: String)
    suspend fun clearGeofences()
}