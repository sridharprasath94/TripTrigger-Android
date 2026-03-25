package com.flash.triptrigger.core.location.service


import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.IBinder
import android.util.Log
import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.notification.NotificationHelper
import com.flash.triptrigger.core.notification.model.NotificationData
import com.flash.triptrigger.feature.map.usecase.CheckGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.ObserveGeofencesUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class TrackingService : Service() {

    private val tag = "TrackingService"

    @Inject
    lateinit var locationProvider: LocationProvider

    @Inject
    lateinit var geofenceRepository: GeofenceRepository

    @Inject
    lateinit var routeRepository: RouteRepository

    @Inject
    lateinit var checkGeofenceUseCase: CheckGeofenceUseCase

    @Inject
    lateinit var observeGeofencesUseCase: ObserveGeofencesUseCase

    @Inject
    lateinit var notificationHelper: NotificationHelper

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var currentGeofences: List<Geofence> = emptyList()
    private val activeGeofences = mutableSetOf<String>()
    private var isTracking = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (isTracking) {
            Log.d(tag, "Service already running, ignoring start")
            return START_NOT_STICKY
        }
        Log.d(tag, "Service started")

        startForeground(
            1,
            notificationHelper.createForegroundNotification()
        )

        isTracking = true
        startLocationUpdates()

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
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

        serviceScope.launch {
            observeGeofencesUseCase().collectLatest { geofences ->
                currentGeofences = geofences
            }
        }
    }

    private fun checkGeofences(location: Location) {
        val triggeredGeofences = checkGeofenceUseCase.execute(
            location,
            currentGeofences,
            activeGeofences
        )

        triggeredGeofences.forEach { geofence ->
            Log.d(tag, "Entered geofence $geofence")
            Log.d(tag, "Active geofences count ${activeGeofences.count()}")
            val latRounded = String.format(Locale.US, "%.2f", geofence.lat)
            val lngRounded = String.format(Locale.US, "%.2f", geofence.lng)
            notificationHelper.showNotification(
                NotificationData(
                    "Entered Location $latRounded $lngRounded with ID:${geofence.id}"
                )
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}