package com.flash.triptrigger.feature.map.presentation

import android.location.Location
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.feature.map.usecase.AddGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.DeleteGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.ObserveGeofencesUseCase
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class MapViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val observeGeofencesUseCase: ObserveGeofencesUseCase,
    private val addGeofenceUseCase: AddGeofenceUseCase,
    private val deleteGeofenceUseCase: DeleteGeofenceUseCase,
    private val locationProvider: LocationProvider,
    private val geofenceManager: GeofenceManager
) : ViewModel() {

    private val _state = MutableStateFlow(MapUiState())
    val state = _state.asStateFlow()

    private val _errorEvents = MutableSharedFlow<MapUiError>()
    val errorEvents = _errorEvents.asSharedFlow()

    // UI Events
    private val _uiEvents = MutableSharedFlow<MapUiEvent>()
    val uiEvents = _uiEvents.asSharedFlow()

    private val _enteredGeofenceIds = mutableSetOf<String>()
    private var isLocationUpdatesStarted = false

    init {
        loadGeofences()
    }

    private fun syncManager(geofences: List<Geofence>) {
        geofenceManager.clearAllGeofences()
        geofences.forEach { geofenceManager.addGeofence(it) }
    }

    fun processIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.OnMapClick -> {
                addGeofence(intent.lat, intent.lng)
            }

            is MapIntent.OnLoadMap -> {
                startLocationUpdates()
            }

            is MapIntent.OnRemoveGeofence -> {
                removeGeofence(intent.id)
            }
        }
    }

    private fun loadGeofences() {
        viewModelScope.launch {
            observeGeofencesUseCase().collect { geofences ->
                _state.update {
                    it.copy(geofences = geofences)
                }

                if (geofences.isEmpty()) {
                    _uiEvents.emit(MapUiEvent.StopGeofenceWorker)
                    _uiEvents.emit(MapUiEvent.StopTracking)
                } else {
                    _uiEvents.emit(MapUiEvent.StartTracking)
                }

                syncManager(geofences)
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

            _state.update {
                it.copy(geofences = it.geofences + newGeofence)
            }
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
                            _errorEvents.emit(MapUiError.PermissionDenied)
                        }

                        LocationResult.Unavailable -> {
//                            _errorEvents.emit(MapUiError.LocationUnavailable)
                        }

                        is LocationResult.Error -> {
                            _errorEvents.emit(MapUiError.Generic(result.message))
                        }
                    }
                }
        }
    }

    private suspend fun handleLocationUpdate(location: Location) {
        val latLng = LatLng(location.latitude, location.longitude)

        // Update current user location
        _state.update {
            it.copy(userLocation = latLng)
        }

        // Check geofences
        checkGeofences(location)
    }

    private suspend fun checkGeofences(location: Location) {
        val geofences = _state.value.geofences
        geofences.forEach { geofence ->

            val result = FloatArray(1)

            Location.distanceBetween(
                location.latitude,
                location.longitude,
                geofence.lat,
                geofence.lng,
                result
            )

            val isInside = result[0] <= geofence.radius

            if (isInside && geofence.id !in _enteredGeofenceIds) {
                // Enter event (trigger only once)
                _enteredGeofenceIds.add(geofence.id)

                _uiEvents.emit(MapUiEvent.GeofenceEntered(geofence.id))
            }

            if (!isInside && geofence.id in _enteredGeofenceIds) {
                // Exit → reset so it can trigger again later
                _enteredGeofenceIds.remove(geofence.id)
            }
        }
    }

    private fun removeGeofence(id: String) {
        viewModelScope.launch {
            deleteGeofenceUseCase.invoke(id)

            _state.update {
                it.copy(geofences = it.geofences.filterNot { gf -> gf.id == id })
            }

            _enteredGeofenceIds.remove(id)

            if (_state.value.geofences.isEmpty()) {
                _uiEvents.emit(MapUiEvent.StopGeofenceWorker)
                _uiEvents.emit(MapUiEvent.StopTracking)
            }
        }
    }
}