package com.flash.triptrigger.core.location.data.repository

import com.flash.triptrigger.BuildConfig
import com.flash.triptrigger.core.location.data.remote.api.DirectionsApiService
import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.flash.triptrigger.core.location.geofence.decodePolyline
import com.google.android.gms.maps.model.LatLng
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteRepositoryImpl @Inject constructor(private val api: DirectionsApiService) :
    RouteRepository {

    private var routePoints: List<LatLng> = emptyList()


    override suspend fun getRoutePoints(
        start: LatLng,
        end: LatLng
    ): List<LatLng> {

        val response = api.getRoute(
            origin = "${start.latitude},${start.longitude}",
            destination = "${end.latitude},${end.longitude}",
            apiKey = BuildConfig.MAPS_API_KEY
        )

        val encoded = response.routes.firstOrNull()
            ?.overviewPolyline
            ?.points ?: return emptyList()

        return decodePolyline(encoded)
    }

    override fun setRoute(points: List<LatLng>) {
        routePoints = points
    }

    override fun getRoute(): List<LatLng> {
        return routePoints
    }

    override fun clearRoute() {
        routePoints = emptyList()
    }
}