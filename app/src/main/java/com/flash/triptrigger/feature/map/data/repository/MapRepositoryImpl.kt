package com.flash.triptrigger.feature.map.data.repository

import android.util.Log
import com.flash.triptrigger.core.database.entity.GeofenceEntity
import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.database.mapper.toDomain
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.feature.map.domain.model.Geofence
import com.flash.triptrigger.feature.map.domain.repository.MapRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MapRepositoryImpl(
    private val geofenceManager: GeofenceManager,
    private val geofenceDao: GeofenceDao
) : MapRepository {

    override fun observeGeofences(): Flow<List<Geofence>> {
        return geofenceDao.observeAll().map { list ->
            list.map { it.toDomain() }
        }
    }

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
        return geofenceDao.getAll().map {
            it.toDomain()
        }
    }

    override suspend fun deleteGeofence(id: String) {
        geofenceDao.deleteById(id)
        geofenceManager.removeGeofence(id)
    }

    override suspend fun clearGeofences() {
        geofenceDao.deleteAll()
        geofenceManager.clearAllGeofences()
    }
}