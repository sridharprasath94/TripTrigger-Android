package com.flash.triptrigger.feature.map.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.feature.map.domain.model.Geofence
import com.flash.triptrigger.feature.map.domain.usecase.AddGeofenceUseCase
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapState
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class MapViewModel @Inject constructor(
    private val addGeofenceUseCase: AddGeofenceUseCase,
    private val locationProvider: LocationProvider
) : ViewModel() {

    private val _state = MutableStateFlow(MapState())
    val state = _state.asStateFlow()

    private val _events = MutableSharedFlow<MapUiError>()
    val events = _events.asSharedFlow()

    fun processIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.OnMapClick -> {
                addGeofence(intent.lat, intent.lng)
            }

            is MapIntent.OnLoadMap -> {
                fetchUserLocation()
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

            _state.value = _state.value.copy(
                geofences = _state.value.geofences + newGeofence
            )
        }
    }

    private fun fetchUserLocation() {
        viewModelScope.launch {
            when (val result = locationProvider.getLastLocation()) {

                is LocationResult.Success -> {
                    val latLng = LatLng(
                        result.location.latitude,
                        result.location.longitude
                    )

                    _state.value = _state.value.copy(
                        userLocation = latLng
                    )
                }

                LocationResult.PermissionDenied -> {
                    _events.emit(MapUiError.PermissionDenied)
                }

                LocationResult.Unavailable -> {
                    _events.emit(MapUiError.LocationUnavailable)
                }

                is LocationResult.Error -> {
                    _events.emit(MapUiError.Generic(result.message))
                }
            }
        }
    }
}