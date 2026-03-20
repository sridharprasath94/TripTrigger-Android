package com.flash.triptrigger.core.location.domain.repository

import com.google.android.gms.maps.model.LatLng

interface RouteRepository {
    suspend fun getRoutePoints(
        start: LatLng,
        end: LatLng
    ): List<LatLng>

    // Set active route (called from UI)
    fun setRoute(points: List<LatLng>)

    // Get current route (used by service)
    fun getRoute(): List<LatLng>

    // Clear route (when trip ends)
    fun clearRoute()
}