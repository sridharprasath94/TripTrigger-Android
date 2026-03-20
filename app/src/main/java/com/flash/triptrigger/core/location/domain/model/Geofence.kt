package com.flash.triptrigger.core.location.domain.model

data class Geofence(
    val id: String,
    val lat: Double,
    val lng: Double,
    val radius: Float
)