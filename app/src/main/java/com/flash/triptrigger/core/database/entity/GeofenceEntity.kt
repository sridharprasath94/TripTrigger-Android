package com.flash.triptrigger.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "geofences")
data class GeofenceEntity(
    @PrimaryKey val id: String,
    val lat: Double,
    val lng: Double,
    val radius: Float
)