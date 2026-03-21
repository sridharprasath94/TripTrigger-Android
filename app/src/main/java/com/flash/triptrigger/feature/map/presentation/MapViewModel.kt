package com.flash.triptrigger.feature.map.presentation

import com.flash.triptrigger.BuildConfig

import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.flash.triptrigger.feature.map.usecase.AddGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.DeleteGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.ObserveGeofencesUseCase
import com.flash.triptrigger.feature.map.utils.clearDestinationSearch
import com.flash.triptrigger.feature.map.utils.clearStartSearch
import com.flash.triptrigger.feature.map.utils.toGeofence
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

inline fun MutableStateFlow<MapUiState>.updateState(
    crossinline block: (MapUiState) -> MapUiState
) {
    this.update { current ->
        val newState = block(current)
        if (BuildConfig.DEBUG) {
            Log.d("MAP_STATE", "$current → $newState")
        }
        newState
    }
}

enum class SearchType {
    START,
    DESTINATION
}

@OptIn(FlowPreview::class)
@HiltViewModel
class MapViewModel @Inject constructor(
    private val observeGeofencesUseCase: ObserveGeofencesUseCase,
    private val addGeofenceUseCase: AddGeofenceUseCase,
    private val deleteGeofenceUseCase: DeleteGeofenceUseCase,
    private val locationProvider: LocationProvider,
    private val geofenceManager: GeofenceManager,
    private val routeRepository: RouteRepository,
    private val placesRepository: PlacesRepository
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

    private val searchQuery = MutableStateFlow("")

    init {
        loadGeofences()
        observeSearchQuery()
    }

    fun observeSearchQuery() {
        viewModelScope.launch {
            searchQuery
                .onEach { query ->
                    if (query.isBlank()) {
                        _state.updateState {
                            when (it.activeSearchType) {
                                SearchType.START -> it.copy(startSearchResults = emptyList())
                                SearchType.DESTINATION -> it.copy(destinationSearchResults = emptyList())
                                else -> it
                            }
                        }
                    }
                }
                .debounce(500)
                .filter { it.length >= 3 }
                .distinctUntilChanged()
                .collectLatest { query ->
                    val results = placesRepository.searchPlaces(query)
                    _state.updateState {
                        when (it.activeSearchType) {
                            SearchType.START -> it.copy(startSearchResults = results)
                            SearchType.DESTINATION -> it.copy(destinationSearchResults = results)
                            else -> it
                        }
                    }
                }
        }
    }

    fun onSearchQueryChanged(query: String, type: SearchType) {
        _state.updateState { it.copy(activeSearchType = type) }
        searchQuery.value = query
    }

    fun processIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.OnLoadMap -> {
                startLocationUpdates()
            }

            is MapIntent.OnMapClick -> {
                addGeofence(intent.latLng)
            }

            is MapIntent.OnStartQueryChanged -> {
                _state.updateState {
                    it.copy(startQuery = intent.query)
                }
            }

            is MapIntent.OnDestinationQueryChanged -> {
                _state.updateState {
                    it.copy(destinationQuery = intent.query)
                }
            }

            is MapIntent.OnStartLocationSelected -> {
                _state.updateState {
                    it.copy(
                        startLocation = intent.latLng,
                        startSearchResults = emptyList()
                    )
                }
            }

            is MapIntent.OnDestinationLocationSelected -> {
                _state.updateState {
                    it.copy(
                        destinationLocation = intent.latLng,
                        destinationSearchResults = emptyList()
                    )
                }
            }

            is MapIntent.OnFetchPlaceForStart -> {
                fetchPlaceForStart(intent.placeId)
            }

            is MapIntent.OnFetchPlaceForDestination -> {
                fetchPlaceForDestination(intent.placeId)
            }

            is MapIntent.OnFetchRoute -> {
                val start = _state.value.startLocation
                val end = _state.value.destinationLocation

                if (start != null && end != null) {
                    setRoute(start, end)
                } else {
                    viewModelScope.launch {
                        _errorEvents.emit(MapUiError.Generic("Select start and destination"))
                    }
                }
            }

            is MapIntent.OnClearRoute -> {
                _state.updateState {
                    it.copy(
                        routePoints = emptyList(),
                        destinationLocation = null
                    )
                }
            }

            is MapIntent.OnAddGeofence -> {
                addGeofence(intent.latLng)
            }

            is MapIntent.OnRemoveGeofence -> {
                removeGeofence(intent.id)
            }

            is MapIntent.OnStartTracking -> {
                viewModelScope.launch {
                    _uiEvents.emit(MapUiEvent.StartTracking)
                }
            }

            is MapIntent.OnStopTracking -> {
                viewModelScope.launch {
                    _uiEvents.emit(MapUiEvent.StopTracking)
                }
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

            _state.updateState {
                it.copy(routePoints = route)
            }

            // 🔥 IMPORTANT: Start tracking AFTER route is ready
            _uiEvents.emit(MapUiEvent.StartTracking)
        }
    }

    private fun loadGeofences() {
        viewModelScope.launch {
            observeGeofencesUseCase().collect { geofences ->
                _state.updateState {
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

    private fun syncManager(geofences: List<Geofence>) {
        geofenceManager.clearAllGeofences()
        geofences.forEach { geofenceManager.addGeofence(it) }
    }

    private fun addGeofence(latLng: LatLng) {
        viewModelScope.launch {
            val newGeofence = latLng.toGeofence()
            addGeofenceUseCase(newGeofence)
            _state.updateState {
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
        // Update current user location
        _state.updateState {
            it.copy(userLocation = LatLng(location.latitude, location.longitude))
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

            _state.updateState {
                it.copy(geofences = it.geofences.filterNot { gf -> gf.id == id })
            }

            _enteredGeofenceIds.remove(id)

            if (_state.value.geofences.isEmpty()) {
                _uiEvents.emit(MapUiEvent.StopGeofenceWorker)
                _uiEvents.emit(MapUiEvent.StopTracking)
            }
        }
    }

    private fun fetchPlace(
        placeId: String,
        onSuccess: (LatLng) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val latLng = placesRepository.getPlaceLatLng(placeId)
                latLng?.let { onSuccess(it) }
            } catch (e: Exception) {
                _errorEvents.emit(MapUiError.Generic("Failed to fetch location $e"))
            }
        }
    }

    private fun fetchPlaceForStart(placeId: String) {
        fetchPlace(placeId) { location ->
            _state.updateState {
                it.copy(startLocation = location).clearStartSearch()
            }
        }
    }

    private fun fetchPlaceForDestination(placeId: String) {
        fetchPlace(placeId) { location ->

            _state.updateState {
                it.copy(destinationLocation = location).clearDestinationSearch()
            }

            withStartLocation { start ->
                setRoute(start, location)
            }
        }
    }

    private fun withStartLocation(block: (LatLng) -> Unit) {
        _state.value.startLocation?.let(block)
    }
}
