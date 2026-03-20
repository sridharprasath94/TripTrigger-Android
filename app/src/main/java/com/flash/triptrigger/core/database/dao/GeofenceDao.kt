package com.flash.triptrigger.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.flash.triptrigger.core.database.entity.GeofenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GeofenceDao {
    @Query("SELECT * FROM geofences")
    fun observeAll(): Flow<List<GeofenceEntity>>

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