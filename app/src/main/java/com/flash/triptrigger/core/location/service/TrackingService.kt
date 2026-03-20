package com.flash.triptrigger.core.location.service


import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.IBinder
import android.util.Log
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.notification.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TrackingService : Service() {

    private val TAG = "TrackingService"

    @Inject
    lateinit var locationProvider: LocationProvider

    @Inject
    lateinit var geofenceManager: GeofenceManager

    @Inject
    lateinit var notificationHelper: NotificationHelper

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val activeGeofences = mutableSetOf<String>()
    private var isTracking = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        Log.d(TAG, "Service started")

        startForeground(
            1,
            notificationHelper.createForegroundNotification()
        )

        if (!isTracking) {
            isTracking = true
            startLocationUpdates()
        }

        return START_STICKY
    }

    private fun startLocationUpdates() {
        Log.d(TAG, "Starting location updates")
        serviceScope.launch {
            locationProvider.getLocationUpdates().collectLatest { result ->
                Log.d(TAG, "Location result received: $result")
                when (result) {
                    is LocationResult.Success -> {
                        Log.d(TAG, "Location: lat=${result.location.latitude}, lng=${result.location.longitude}")
                        checkGeofences(result.location)
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun checkGeofences(location: Location) {
        val geofences = geofenceManager.getAllGeofences()
        Log.d(TAG, "Checking geofences with count ${geofences.count()}")
        geofences.forEach { geofence ->
            Log.d(TAG, "Evaluating geofence ${geofence.id}")
            val result = FloatArray(1)

            Location.distanceBetween(
                location.latitude,
                location.longitude,
                geofence.lat,
                geofence.lng,
                result
            )

            val isInside = result[0] <= geofence.radius
            Log.d(TAG, "Distance=${result[0]}, radius=${geofence.radius}, isInside=$isInside")

            if (isInside && geofence.id !in activeGeofences) {
                Log.d(TAG, "Entered geofence ${geofence.id}")
                activeGeofences.add(geofence.id)

                notificationHelper.showGeofenceNotification(
                    "Foreground: Entered ${geofence.id}"
                )
            } else if (!isInside && geofence.id in activeGeofences) {
                Log.d(TAG, "Exited geofence ${geofence.id}")
                activeGeofences.remove(geofence.id)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}