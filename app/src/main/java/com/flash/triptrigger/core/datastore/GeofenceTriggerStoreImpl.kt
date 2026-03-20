package com.flash.triptrigger.core.datastore

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import androidx.core.content.edit

class GeofenceTriggerStoreImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : GeofenceTriggerStore {

    private val prefs = context.getSharedPreferences("geofence_prefs", Context.MODE_PRIVATE)

    override fun getTriggeredIds(): MutableSet<String> {
        return prefs.getStringSet("triggered_ids", emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    override fun saveTriggeredIds(ids: Set<String>) {
        prefs.edit { putStringSet("triggered_ids", ids) }
    }
}