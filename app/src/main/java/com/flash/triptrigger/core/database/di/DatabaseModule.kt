package com.flash.triptrigger.core.database.di

import android.content.Context
import androidx.room.Room
import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.database.dao.RouteDao
import com.flash.triptrigger.core.database.db.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "triptrigger_db"
        ) .fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideGeofenceDao(
        database: AppDatabase
    ): GeofenceDao {
        return database.geofenceDao()
    }

    @Provides
    fun provideRouteDao(
        database: AppDatabase
    ): RouteDao {
        return database.routeDao()
    }
}