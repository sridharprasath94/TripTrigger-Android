package com.flash.triptrigger.feature.map.usecase

import android.location.Location
import com.google.android.gms.maps.model.LatLng
import jakarta.inject.Inject

class TrimRouteUseCase @Inject constructor() {

    fun execute(
        location: Location,
        route: List<LatLng>
    ): List<LatLng> {

        if (route.isEmpty()) return route

        val closestIndex = findClosestPointIndex(location, route)

        return if (closestIndex > 0 && closestIndex < route.size) {
            route.drop(closestIndex)
        } else {
            route
        }
    }

    private fun findClosestPointIndex(
        location: Location,
        route: List<LatLng>
    ): Int {
        var minDistance = Float.MAX_VALUE
        var closestIndex = 0
        val results = FloatArray(1)

        route.forEachIndexed { index, point ->
            Location.distanceBetween(
                location.latitude,
                location.longitude,
                point.latitude,
                point.longitude,
                results
            )

            if (results[0] < minDistance) {
                minDistance = results[0]
                closestIndex = index
            }
        }

        return closestIndex
    }
}