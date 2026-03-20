package com.flash.triptrigger.core.location.di

import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.core.location.data.repository.GeofenceRepositoryImpl
import com.flash.triptrigger.core.location.domain.repository.GeofenceRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object GeofenceModule {

    @Provides
    fun provideGeofenceRepository(
        manager: GeofenceManager,
        dao: GeofenceDao
    ): GeofenceRepository {
        return GeofenceRepositoryImpl(manager, dao)
    }
}