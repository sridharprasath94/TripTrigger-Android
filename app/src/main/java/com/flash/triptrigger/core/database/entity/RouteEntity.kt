package com.flash.triptrigger.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "route")
data class RouteEntity(
    @PrimaryKey val id: Int = 1,
    val encodedPolyline: String,
    val startName: String?,
    val destinationName: String?,
    val timestamp: Long
)