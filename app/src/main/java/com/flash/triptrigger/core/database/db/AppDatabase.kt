package com.flash.triptrigger.core.database.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.database.entity.GeofenceEntity

@Database(
    entities = [GeofenceEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun geofenceDao(): GeofenceDao
}