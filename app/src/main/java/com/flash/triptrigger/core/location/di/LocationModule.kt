package com.flash.triptrigger.core.location.di

import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.location.provider.LocationProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {

    @Binds
    abstract fun bindLocationProvider(
        impl: LocationProviderImpl
    ): LocationProvider
}