package com.flash.triptrigger.core.location.geofence

import android.content.Context
import android.util.Log
import com.flash.triptrigger.feature.map.domain.model.Geofence
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject

class GeofenceManager @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    fun addGeofence(geofence: Geofence) {
        Log.d("Geofence", "Added: $geofence")
    }
}