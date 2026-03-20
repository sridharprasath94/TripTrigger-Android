package com.flash.triptrigger.core.location.geofence

import android.content.Context
import android.util.Log
import com.flash.triptrigger.core.location.domain.model.Geofence
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import java.util.concurrent.ConcurrentHashMap

class GeofenceManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    // In-memory store (for now)
    private val geofences = ConcurrentHashMap<String, Geofence>()

    fun addGeofence(geofence: Geofence) {
        geofences[geofence.id] = geofence
        Log.d("GeofenceManager", "Added geofence: $geofence")
    }

    fun removeGeofence(id: String) {
        geofences.remove(id)
        Log.d("GeofenceManager", "Removed geofence with id: $id")
    }

    fun clearAllGeofences() {
        geofences.clear()
        Log.d("GeofenceManager", "Cleared all geofences")
    }

    fun getAllGeofences(): List<Geofence> {
        return geofences.values.toList()
    }
}