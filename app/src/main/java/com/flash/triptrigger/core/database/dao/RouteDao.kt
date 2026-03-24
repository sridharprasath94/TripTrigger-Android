package com.flash.triptrigger.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.flash.triptrigger.core.database.entity.RouteEntity

@Dao
interface RouteDao {

    @Query("SELECT * FROM route WHERE id = 1")
    suspend fun getRoute(): RouteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRoute(route: RouteEntity)

    @Query("DELETE FROM route")
    suspend fun clearRoute()
}