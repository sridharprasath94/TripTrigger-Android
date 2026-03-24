package com.flash.triptrigger.core.location.data.repository

import com.flash.triptrigger.BuildConfig
import com.flash.triptrigger.core.database.dao.RouteDao
import com.flash.triptrigger.core.location.data.remote.api.DirectionsApiService
import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.flash.triptrigger.core.location.geofence.decodePolyline
import com.flash.triptrigger.core.location.geofence.encodePolyline
import com.google.android.gms.maps.model.LatLng
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteRepositoryImpl @Inject constructor(
    private val api: DirectionsApiService,
    private val routeDao: RouteDao
) : RouteRepository {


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

        val decoded = decodePolyline(encoded)

        // Save to DB
        routeDao.saveRoute(
            com.flash.triptrigger.core.database.entity.RouteEntity(
                encodedPolyline = encoded,
                startName = null,
                destinationName = null,
                timestamp = System.currentTimeMillis()
            )
        )

        return decoded
    }

    override fun setRoute(points: List<LatLng>) {
        val encoded = encodePolyline(points)
        kotlinx.coroutines.runBlocking {
            routeDao.saveRoute(
                com.flash.triptrigger.core.database.entity.RouteEntity(
                    encodedPolyline = encoded,
                    startName = null,
                    destinationName = null,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    override fun getRoute(): List<LatLng> {
        val entity = kotlinx.coroutines.runBlocking {
            routeDao.getRoute()
        }
        return entity?.let {
            decodePolyline(it.encodedPolyline)
        } ?: emptyList()
    }

    override fun clearRoute() {
        kotlinx.coroutines.runBlocking {
            routeDao.clearRoute()
        }
    }
}