package com.flash.triptrigger.feature.map.domain.model

data class Geofence(
    val id: String,
    val lat: Double,
    val lng: Double,
    val radius: Float
)