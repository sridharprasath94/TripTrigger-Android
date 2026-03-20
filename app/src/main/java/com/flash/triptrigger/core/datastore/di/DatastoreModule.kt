package com.flash.triptrigger.core.datastore.di

import com.flash.triptrigger.core.datastore.GeofenceTriggerStore
import com.flash.triptrigger.core.datastore.GeofenceTriggerStoreImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatastoreModule {

    @Binds
    @Singleton
    abstract fun bindGeofenceTriggerStore(
        impl: GeofenceTriggerStoreImpl
    ): GeofenceTriggerStore
}