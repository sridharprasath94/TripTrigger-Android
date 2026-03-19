package com.flash.triptrigger.core.location.model

import android.location.Location

sealed class LocationResult {

    data class Success(val location: Location) : LocationResult()

    object PermissionDenied : LocationResult()

    object Unavailable : LocationResult()

    data class Error(val message: String) : LocationResult()
}