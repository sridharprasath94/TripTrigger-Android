package com.flash.triptrigger.feature.map.presentation

import android.location.Location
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
import kotlinx.coroutines.flow.collectLatest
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

    private val _activeGeofences = mutableSetOf<String>()
    private var isLocationUpdatesStarted = false

    fun processIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.OnMapClick -> {
                addGeofence(intent.lat, intent.lng)
            }

            is MapIntent.OnLoadMap -> {
                startLocationUpdates()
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

    private fun startLocationUpdates() {
        if (isLocationUpdatesStarted) return
        isLocationUpdatesStarted = true
        viewModelScope.launch {
            locationProvider.getLocationUpdates()
                .collectLatest { result ->
                    when (result) {

                        is LocationResult.Success -> {
                            handleLocationUpdate(result.location)
                        }

                        LocationResult.PermissionDenied -> {
                            _events.emit(MapUiError.PermissionDenied)
                        }

                        LocationResult.Unavailable -> {
                        }

                        is LocationResult.Error -> {
                            _events.emit(MapUiError.Generic(result.message))
                        }
                    }
                }
        }
    }

    private fun handleLocationUpdate(location: Location) {

        val latLng = LatLng(location.latitude, location.longitude)

        // Update current user location
        _state.value = _state.value.copy(
            userLocation = latLng
        )

        // Check geofences
        checkGeofences(location)
    }

    private fun checkGeofences(location: Location) {

        _state.value.geofences.forEach { geofence ->

            val result = FloatArray(1)

            Location.distanceBetween(
                location.latitude,
                location.longitude,
                geofence.lat,
                geofence.lng,
                result
            )

            val isInside = result[0] <= geofence.radius

            if (isInside && geofence.id !in _activeGeofences) {
                // Enter event (trigger only once)
                _activeGeofences.add(geofence.id)

                viewModelScope.launch {
                    _events.emit(
                        MapUiError.Generic("Entered geofence ${geofence.id}")
                    )
                }
            }

            if (!isInside && geofence.id in _activeGeofences) {
                // Exit → reset so it can trigger again later
                _activeGeofences.remove(geofence.id)
            }
        }
    }
}