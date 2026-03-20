package com.flash.triptrigger.core.database.mapper

import com.flash.triptrigger.core.database.entity.GeofenceEntity
import com.flash.triptrigger.core.location.domain.model.Geofence

fun GeofenceEntity.toDomain(): Geofence {
    return Geofence(
        id = id,
        lat = lat,
        lng = lng,
        radius = radius
    )
}

fun Geofence.toEntity(): GeofenceEntity {
    return GeofenceEntity(
        id = id,
        lat = lat,
        lng = lng,
        radius = radius
    )
}