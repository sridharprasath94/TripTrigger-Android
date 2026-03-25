package com.flash.triptrigger.core.location.di

import com.flash.triptrigger.core.location.data.repository.PlacesRepositoryImpl
import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import com.google.android.libraries.places.api.net.PlacesClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object PlacesModule {

    @Provides
    fun providePlacesRepository(
        placesClient: PlacesClient
    ): PlacesRepository {
        return PlacesRepositoryImpl(placesClient)
    }
}