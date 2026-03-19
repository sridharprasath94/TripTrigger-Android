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

interface LocationProvider {
    suspend fun getLastLocation(): LocationResult
}

class LocationProviderImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : LocationProvider {

    override suspend fun getLastLocation(): LocationResult {

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            return LocationResult.PermissionDenied
        }

        val client = LocationServices.getFusedLocationProviderClient(context)

        return try {
            suspendCancellableCoroutine { continuation ->

                val task = client.lastLocation

                task.addOnSuccessListener { location ->
                    if (continuation.isActive) {
                        if (location != null) {
                            continuation.resume(LocationResult.Success(location))
                        } else {
                            continuation.resume(LocationResult.Unavailable)
                        }
                    }
                }

                task.addOnFailureListener { exception ->
                    if (continuation.isActive) {
                        continuation.resume(
                            LocationResult.Error(
                                exception.localizedMessage ?: "Location fetch failed"
                            )
                        )
                    }
                }

                continuation.invokeOnCancellation {
                    // No explicit cancel available for lastLocation, kept for symmetry/safety
                }
            }
        } catch (_: SecurityException) {
            LocationResult.PermissionDenied
        }
    }
}