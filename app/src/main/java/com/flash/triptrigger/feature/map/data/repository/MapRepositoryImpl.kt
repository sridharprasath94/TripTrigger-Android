package com.flash.triptrigger.feature.map.data.repository

import com.flash.triptrigger.core.database.entity.GeofenceEntity
import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.feature.map.domain.model.Geofence
import com.flash.triptrigger.feature.map.domain.repository.MapRepository

class MapRepositoryImpl(
    private val geofenceManager: GeofenceManager,
    private val geofenceDao: GeofenceDao
) : MapRepository {

    override suspend fun addGeofence(geofence: Geofence) {

        // Save to DB
        geofenceDao.insert(
            GeofenceEntity(
                id = geofence.id,
                lat = geofence.lat,
                lng = geofence.lng,
                radius = geofence.radius
            )
        )

        // Register system geofence
        geofenceManager.addGeofence(geofence)
    }

    override suspend fun getGeofences(): List<Geofence> {
        // Temporary stub until Room is fully implemented
        return emptyList()
    }

    override suspend fun deleteGeofence(id: String) {
        geofenceDao.deleteById(id = id)
    }

    override suspend fun clearGeofences() {
        geofenceDao.deleteAll()
    }
}