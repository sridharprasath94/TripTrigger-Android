package com.flash.triptrigger.feature.map.utils

import com.flash.triptrigger.core.location.domain.model.Geofence
import com.google.android.gms.maps.model.LatLng


fun LatLng.toGeofence(
    radius: Float = 200f
): Geofence {
    return Geofence(
        id = System.currentTimeMillis().toString(),
        lat = this.latitude,
        lng = this.longitude,
        radius = radius
    )
}