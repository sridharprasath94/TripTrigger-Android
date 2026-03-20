package com.flash.triptrigger.feature.map.di

import com.flash.triptrigger.core.database.dao.GeofenceDao
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.feature.map.data.repository.MapRepositoryImpl
import com.flash.triptrigger.feature.map.domain.repository.MapRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object MapModule {

    @Provides
    fun provideMapRepository(
        manager: GeofenceManager,
        dao: GeofenceDao
    ): MapRepository {
        return MapRepositoryImpl(manager, dao)
    }
}