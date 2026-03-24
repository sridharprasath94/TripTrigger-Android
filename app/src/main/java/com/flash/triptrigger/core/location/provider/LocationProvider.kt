package com.flash.triptrigger.core.location.provider

import android.content.Context
import com.google.android.gms.location.LocationServices
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.coroutines.resume
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.flash.triptrigger.core.location.model.LocationResult
import kotlinx.coroutines.suspendCancellableCoroutine
import android.annotation.SuppressLint
import android.location.Location
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult as GmsLocationResult
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose

interface LocationProvider {
    fun getLocationUpdates(): Flow<LocationResult>
    suspend fun getCurrentLocation(): LocationResult
}

class LocationProviderImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : LocationProvider {

    override fun getLocationUpdates(): Flow<LocationResult> = callbackFlow {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            trySend(LocationResult.PermissionDenied)
            close()
            return@callbackFlow
        }

        val client = LocationServices.getFusedLocationProviderClient(context)

        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            5000L
        )
            .setMinUpdateIntervalMillis(3000L)
            .setMinUpdateDistanceMeters(10f)
            .build()

        val callback = object : LocationCallback() {

            override fun onLocationResult(result: GmsLocationResult) {
                result.lastLocation?.let { location ->
                    trySend(LocationResult.Success(location)).isSuccess
                }
            }

            override fun onLocationAvailability(availability: LocationAvailability) {
                if (!availability.isLocationAvailable) {
                    trySend(LocationResult.Unavailable)
                }
            }
        }

        try {
            client.requestLocationUpdates(
                request,
                callback,
                context.mainLooper
            )
        } catch (e: SecurityException) {
            trySend(LocationResult.PermissionDenied)
            close(e)
            return@callbackFlow
        }

        awaitClose {
            client.removeLocationUpdates(callback)
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationResult {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            return LocationResult.PermissionDenied
        }

        val client = LocationServices.getFusedLocationProviderClient(context)

        return suspendCancellableCoroutine { cont ->
            client.lastLocation
                .addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        cont.resume(LocationResult.Success(location))
                    } else {
                        cont.resume(LocationResult.Unavailable)
                    }
                }
                .addOnFailureListener {
                    cont.resume(LocationResult.Error("Failed to get location"))
                }
        }
    }
}