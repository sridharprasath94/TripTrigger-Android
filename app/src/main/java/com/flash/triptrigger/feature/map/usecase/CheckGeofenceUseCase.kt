package com.flash.triptrigger.feature.map.usecase

import android.location.Location
import com.flash.triptrigger.core.location.domain.model.Geofence
import jakarta.inject.Inject

class CheckGeofenceUseCase @Inject constructor(){
    fun execute(
        location: Location,
        geofences: List<Geofence>,
        enteredIds: MutableSet<String>
    ): List<Geofence> {

        val triggered = mutableListOf<Geofence>()

        geofences.forEach { geofence ->

            val result = FloatArray(1)

            Location.distanceBetween(
                location.latitude,
                location.longitude,
                geofence.lat,
                geofence.lng,
                result
            )

            val isInside = result[0] <= geofence.radius

            if (isInside && geofence.id !in enteredIds) {
                enteredIds.add(geofence.id)
                triggered.add(geofence)
            }

            if (!isInside && geofence.id in enteredIds) {
                enteredIds.remove(geofence.id)
            }
        }

        return triggered
    }
}