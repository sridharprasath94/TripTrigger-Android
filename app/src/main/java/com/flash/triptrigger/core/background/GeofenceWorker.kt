package com.flash.triptrigger.core.background

import android.content.Context
import android.location.Location
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.flash.triptrigger.core.datastore.GeofenceTriggerStore
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.notification.NotificationHelper
import com.flash.triptrigger.core.notification.model.NotificationData
import com.flash.triptrigger.feature.map.usecase.ObserveGeofencesUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class GeofenceWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val locationProvider: LocationProvider,
    private val observeGeofencesUseCase: ObserveGeofencesUseCase,
    private val notificationHelper: NotificationHelper,
    private val triggerStore: GeofenceTriggerStore
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val location = when (val locationResult = locationProvider.getCurrentLocation()) {
                is LocationResult.Success -> locationResult.location
                else -> return Result.retry()
            }

            val geofences = observeGeofencesUseCase().first() // get current snapshot

            val triggeredIds = triggerStore.getTriggeredIds()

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

                if (isInside && !triggeredIds.contains(geofence.id)) {
                    notificationHelper.showNotification(
                        NotificationData("Work manager : Entered geofence ${geofence.id}")
                    )
                    triggeredIds.add(geofence.id)
                } else if (!isInside && triggeredIds.contains(geofence.id)) {
                    //  RESET when user leaves
                    triggeredIds.remove(geofence.id)
                }
            }

            triggerStore.saveTriggeredIds(triggeredIds)

            Result.success()

        } catch (_: Exception) {
            Result.retry()
        }
    }
}