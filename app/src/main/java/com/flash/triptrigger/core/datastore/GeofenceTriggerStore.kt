package com.flash.triptrigger.core.datastore

interface GeofenceTriggerStore {
    fun getTriggeredIds(): MutableSet<String>
    fun saveTriggeredIds(ids: Set<String>)
}