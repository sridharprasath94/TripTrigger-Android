package com.flash.triptrigger.core.location.service


import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.IBinder
import android.util.Log
import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.notification.NotificationHelper
import com.flash.triptrigger.feature.map.usecase.CheckGeofenceUseCase
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TrackingService : Service() {

    private val TAG = "TrackingService"

    @Inject
    lateinit var locationProvider: LocationProvider

    @Inject
    lateinit var geofenceRepository: GeofenceRepository

    @Inject
    lateinit var routeRepository: RouteRepository

    @Inject
    lateinit var checkGeofenceUseCase: CheckGeofenceUseCase

    @Inject
    lateinit var notificationHelper: NotificationHelper

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeGeofences = mutableSetOf<String>()
    private var isTracking = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (isTracking) {
            Log.d(TAG, "Service already running, ignoring start")
            return START_STICKY
        }
        Log.d(TAG, "Service started")

        startForeground(
            1,
            notificationHelper.createForegroundNotification()
        )

        if (isTracking) return START_STICKY

        isTracking = true
        startLocationUpdates()

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        isTracking = false
    }

    private fun startLocationUpdates() {
        serviceScope.launch {
            locationProvider.getLocationUpdates().collectLatest { result ->
                when (result) {
                    is LocationResult.Success -> {
                        checkGeofences(result.location)
                    }

                    else -> Unit
                }
            }
        }
    }

    private suspend fun checkGeofences(location: Location) {
        val geofences = geofenceRepository.getGeofences()
        val routePoints = routeRepository.getRoute()
        Log.d(TAG, "Route points count: ${routePoints.size}")
        routePoints.take(5).forEachIndexed { index, point ->
            Log.d(TAG, "RoutePoint[$index]: lat=${point.latitude}, lng=${point.longitude}")
        }
        if (routePoints.isEmpty()) {
            Log.d(TAG, "No route points available. Skipping geofence check")
            return
        }
        val triggeredGeofences = checkGeofenceUseCase.execute(
            location,
            geofences,
            activeGeofences
        )

        triggeredGeofences.forEach { geofenceId ->
            Log.d(TAG, "Entered geofence $geofenceId")

            notificationHelper.showGeofenceNotification(
                "Entered $geofenceId"
            )
        }
//
//        geofences.forEach {
//
//            Log.d(TAG, "Geofence: id=${it.id}, lat=${it.lat}, lng=${it.lng}")
//        }
//        val filteredGeofences = geofences.filter { geofence ->
//            routePoints.any { point ->
//                val result = FloatArray(1)
//                Location.distanceBetween(
//                    point.latitude,
//                    point.longitude,
//                    geofence.lat,
//                    geofence.lng,
//                    result
//                )
//                result[0] <= 1000 // route proximity threshold
//            }
//        }
//        Log.d(TAG, "Filtered geofences count: ${filteredGeofences.size}")
//
//        filteredGeofences.forEach { geofence ->
//            val result = FloatArray(1)
//            Location.distanceBetween(
//                location.latitude,
//                location.longitude,
//                geofence.lat,
//                geofence.lng,
//                result
//            )
//
//            val isInside = result[0] <= geofence.radius + 50
//
//            if (isInside && geofence.id !in activeGeofences) {
//                Log.d(TAG, "Entered geofence ${geofence.id}")
//                activeGeofences.add(geofence.id)
//
//                notificationHelper.showGeofenceNotification(
//                    "Foreground: Entered ${geofence.id}"
//                )
//            } else if (!isInside && geofence.id in activeGeofences) {
//                Log.d(TAG, "Exited geofence ${geofence.id}")
//                activeGeofences.remove(geofence.id)
//            }
//        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}