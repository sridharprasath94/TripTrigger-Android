package com.flash.triptrigger.feature.map.domain.repository

import com.flash.triptrigger.feature.map.domain.model.Geofence

interface MapRepository {
    suspend fun addGeofence(geofence: Geofence)
    suspend fun getGeofences(): List<Geofence>
}