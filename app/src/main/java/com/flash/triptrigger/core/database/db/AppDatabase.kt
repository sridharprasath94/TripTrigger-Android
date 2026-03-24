package com.flash.triptrigger.core.database.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.database.dao.RouteDao
import com.flash.triptrigger.core.database.entity.GeofenceEntity
import com.flash.triptrigger.core.database.entity.RouteEntity

@Database(
    entities = [
        GeofenceEntity::class,
        RouteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun geofenceDao(): GeofenceDao
    abstract fun routeDao(): RouteDao
}