package com.flash.triptrigger.core.location.di

import android.content.Context
import com.flash.triptrigger.core.location.data.repository.PlacesRepositoryImpl
import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.net.PlacesClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object PlacesModule {
    @Provides
    @Singleton
    fun providePlacesClient(
        @ApplicationContext context: Context
    ): PlacesClient {
        return Places.createClient(context)
    }

    @Provides
    fun providePlacesRepository(
        placesClient: PlacesClient
    ): PlacesRepository {
        return PlacesRepositoryImpl(placesClient)
    }
}