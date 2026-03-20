package com.flash.triptrigger.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.flash.triptrigger.core.database.entity.GeofenceEntity

@Dao
interface GeofenceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(geofence: GeofenceEntity)

    @Query("SELECT * FROM geofences")
    suspend fun getAll(): List<GeofenceEntity>

    // ✅ Delete single geofence
    @Query("DELETE FROM geofences WHERE id = :id")
    suspend fun deleteById(id: String)

    // ✅ Delete all (reset)
    @Query("DELETE FROM geofences")
    suspend fun deleteAll()
}