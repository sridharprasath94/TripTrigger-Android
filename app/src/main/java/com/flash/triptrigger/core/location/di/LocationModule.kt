package com.flash.triptrigger.core.location.di

import android.content.Context
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.location.provider.LocationProviderImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object LocationModule {

    @Provides
    fun provideLocationRepository(@ApplicationContext context: Context): LocationProvider {
        return LocationProviderImpl(context = context)
    }
}