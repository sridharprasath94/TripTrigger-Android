package com.flash.triptrigger.feature.map.presentation

import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.flash.triptrigger.feature.map.presentation.mvi.SelectionMode
import com.flash.triptrigger.feature.map.usecase.AddGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.DeleteGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.ObserveGeofencesUseCase
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val observeGeofencesUseCase: ObserveGeofencesUseCase,
    private val addGeofenceUseCase: AddGeofenceUseCase,
    private val deleteGeofenceUseCase: DeleteGeofenceUseCase,
    private val locationProvider: LocationProvider,
    private val geofenceManager: GeofenceManager,
    private val routeRepository: RouteRepository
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
            is MapIntent.OnStartSelected -> {
                _state.update {
                    it.copy(startPoint = intent.latLng)
                }
            }

            is MapIntent.OnDestinationSelected -> {
                _state.update {
                    it.copy(endPoint = intent.latLng)
                }

                val start = _state.value.startPoint
                val end = intent.latLng

                if (start != null) {
                    setRoute(start, end)
                } else {
                    viewModelScope.launch {
                        _errorEvents.emit(MapUiError.Generic("Please select start point first"))
                    }
                }
            }
            is MapIntent.OnSelectStartPoint -> {
                _state.update {
                    it.copy(selectionMode = SelectionMode.START)
                }
            }

            is MapIntent.OnSelectDestinationPoint -> {
                _state.update {
                    it.copy(selectionMode = SelectionMode.DESTINATION)
                }
            }
            is MapIntent.OnMapClick -> {
                val point = LatLng(intent.lat, intent.lng)

                when (_state.value.selectionMode) {

                    SelectionMode.START -> {
                        _state.update {
                            it.copy(
                                startPoint = point,
                                selectionMode = SelectionMode.NONE
                            )
                        }
                    }

                    SelectionMode.DESTINATION -> {
                        val start = _state.value.startPoint

                        _state.update {
                            it.copy(
                                endPoint = point,
                                selectionMode = SelectionMode.NONE
                            )
                        }

                        if (start != null) {
                            setRoute(start, point)
                        } else {
                            viewModelScope.launch {
                                _errorEvents.emit(MapUiError.Generic("Please select start point first"))
                            }
                        }
                    }

                    else -> {
                        // fallback: still allow manual geofence if needed
                        addGeofence(intent.lat, intent.lng)
                    }
                }
            }

            is MapIntent.OnLoadMap -> {
                startLocationUpdates()
            }

            is MapIntent.OnRemoveGeofence -> {
                removeGeofence(intent.id)
            }

            is MapIntent.OnSearchRoute -> {
                searchRoute(intent.start, intent.end)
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


    private fun searchRoute(start: String, end: String) {
        viewModelScope.launch {
            try {
                val startLatLng = geocode(start)
                val endLatLng = geocode(end)

                if (startLatLng == null || endLatLng == null) {
                    _errorEvents.emit(MapUiError.Generic("Invalid location"))
                    return@launch
                }

                setRoute(startLatLng, endLatLng)

            } catch (e: Exception) {
                _errorEvents.emit(MapUiError.Generic(e.message ?: "Route error"))
            }
        }
    }

    private suspend fun geocode(address: String): LatLng? {
        return withContext(Dispatchers.IO) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {

                    // ✅ New API (API 33+)
                    suspendCancellableCoroutine { continuation ->
                        geocoder.getFromLocationName(address, 1) { addresses ->
                            if (continuation.isActive) {
                                val result = addresses.firstOrNull()?.let {
                                    LatLng(it.latitude, it.longitude)
                                }
                                continuation.resume(result)
                            }
                        }
                    }

                } else {
                    // ✅ Old API (below 33)
                    val addresses = geocoder.getFromLocationName(address, 1)
                    addresses?.firstOrNull()?.let {
                        LatLng(it.latitude, it.longitude)
                    }
                }

            } catch (e: Exception) {
                null
            }
        }
    }

    fun setRoute(start: LatLng, end: LatLng) {
        viewModelScope.launch {

            val route = routeRepository.getRoutePoints(start, end)

            if (route.isEmpty()) {
                _errorEvents.emit(MapUiError.Generic("No route found"))
                return@launch
            }

            Log.d("Route", "Fetched route size: ${route.size}")

            routeRepository.setRoute(route)

            _state.update {
                it.copy(routePoints = route)
            }

            // 🔥 IMPORTANT: Start tracking AFTER route is ready
            _uiEvents.emit(MapUiEvent.StartTracking)
        }
    }
}