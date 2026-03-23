package com.flash.triptrigger.core.location.di

import android.content.Context
import com.flash.triptrigger.core.location.data.repository.PlacesRepositoryImpl
import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object PlacesModule {

    @Provides
    fun providePlacesRepository(
        @ApplicationContext context: Context
    ): PlacesRepository {
        return PlacesRepositoryImpl(context)
    }
}