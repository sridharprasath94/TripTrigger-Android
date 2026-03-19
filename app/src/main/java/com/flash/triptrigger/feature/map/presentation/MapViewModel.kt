package com.flash.triptrigger.feature.map.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flash.triptrigger.feature.map.domain.model.Geofence
import com.flash.triptrigger.feature.map.domain.usecase.AddGeofenceUseCase
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapState
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class MapViewModel @Inject constructor(
    private val addGeofenceUseCase: AddGeofenceUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(MapState())
    val state = _state.asStateFlow()

    fun processIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.OnMapClick -> {
                addGeofence(intent.lat, intent.lng)
            }
            is MapIntent.OnLoadMap -> {

            }
        }
    }

    private fun addGeofence(lat: Double, lng: Double) {
        viewModelScope.launch {

            val newGeofence = Geofence(
                id = System.currentTimeMillis().toString(),
                lat = lat,
                lng = lng,
                radius = 200f
            )

            addGeofenceUseCase(newGeofence)

            // ✅ THIS IS MISSING
            _state.value = _state.value.copy(
                geofences = _state.value.geofences + newGeofence
            )
        }
    }
}