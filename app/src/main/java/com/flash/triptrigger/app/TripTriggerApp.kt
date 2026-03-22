package com.flash.triptrigger.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.flash.triptrigger.BuildConfig
import com.flash.triptrigger.core.notification.NotificationHelper
import com.google.android.libraries.places.api.Places
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject


@HiltAndroidApp
class TripTriggerApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Ensure notification channel is created before any foreground service starts
        val notificationHelper = NotificationHelper(this)
        notificationHelper.createChannelIfNeeded()
        if (!Places.isInitialized()) {
            Places.initialize(this, BuildConfig.MAPS_API_KEY, java.util.Locale.getDefault())
        }
    }
}
