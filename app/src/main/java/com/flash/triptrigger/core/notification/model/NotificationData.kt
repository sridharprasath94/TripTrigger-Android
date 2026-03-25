package com.flash.triptrigger.core.notification.model

import androidx.core.app.NotificationCompat
import com.flash.triptrigger.R
import com.flash.triptrigger.core.notification.NotificationHelper

data class NotificationData(
    val message: String,
    val title: String = "TripTrigger",
    val channelId: String = NotificationHelper.CHANNEL_ID,
    val notificationId: Int = System.currentTimeMillis().toInt(),
    val isOngoing: Boolean = false,
    val priority: Int = NotificationCompat.PRIORITY_HIGH,
    val smallIcon: Int = R.drawable.ic_launcher_foreground
)