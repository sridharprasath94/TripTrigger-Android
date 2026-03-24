package com.flash.triptrigger.feature.map.presentation

import android.location.Location
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flash.triptrigger.BuildConfig
import com.flash.triptrigger.core.location.domain.model.Geofence
import com.flash.triptrigger.core.location.geofence.GeofenceManager
import com.flash.triptrigger.core.location.model.LocationResult
import com.flash.triptrigger.core.location.provider.LocationProvider
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiError
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiEvent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.flash.triptrigger.feature.map.usecase.AddGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.CheckGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.DeleteGeofenceUseCase
import com.flash.triptrigger.feature.map.usecase.GetPlaceLatLngUseCase
import com.flash.triptrigger.feature.map.usecase.GetRouteUseCase
import com.flash.triptrigger.feature.map.usecase.GetSearchedPlacesUseCase
import com.flash.triptrigger.feature.map.usecase.ObserveGeofencesUseCase
import com.flash.triptrigger.feature.map.usecase.TrimRouteUseCase
import com.flash.triptrigger.feature.map.utils.clearDestinationSearch
import com.flash.triptrigger.feature.map.utils.clearStartSearch
import com.flash.triptrigger.feature.map.utils.toGeofence
import com.flash.triptrigger.feature.map.utils.toLatLng
import com.google.android.gms.maps.model.LatLng
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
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
    private val getRouteUseCase: GetRouteUseCase,
    private val checkGeofenceUseCase: CheckGeofenceUseCase,
    private val getSearchedPlacesUseCase: GetSearchedPlacesUseCase,
    private val getPlaceLatLngUseCase: GetPlaceLatLngUseCase,
    private val trimRouteUseCase: TrimRouteUseCase,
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

    private var locationJob: Job? = null

    init {
        loadGeofences()
        observeSearchQuery()
    }

    fun processIntent(intent: MapIntent) {
        when (intent) {
            is MapIntent.OnLoadMap -> {
                startLocationUpdates()
            }

            is MapIntent.OnMapClick -> {
                addGeofence(intent.latLng)
            }

            is MapIntent.OnSearchQueryChanged -> {
                _state.updateState {
                    when (intent.searchType) {
                        SearchType.START -> it.copy(
                            activeSearchType = intent.searchType,
                            startQuery = intent.query
                        )

                        SearchType.DESTINATION -> it.copy(
                            activeSearchType = intent.searchType,
                            destinationQuery = intent.query
                        )
                    }
                }
            }

            is MapIntent.OnCurrentLocationIconSelected -> {
                _state.updateState {
                    it.copy(
                        startQuery = "",
                        startLocation = it.userLocation,
                        activeSearchType = null
                    ).clearStartSearch()
                }
                if (_state.value.startLocation != null && _state.value.destinationLocation != null) {
                    tryCreateRoute()
                }
            }

            is MapIntent.OnStartLocationSelected -> {
                _state.updateState {
                    it.copy(
                        startLocation = intent.latLng,
                        activeSearchType = null
                    ).clearStartSearch()
                }
                if (_state.value.startLocation != null && _state.value.destinationLocation != null) {
                    tryCreateRoute()
                }
            }

            is MapIntent.OnDestinationLocationSelected -> {
                _state.updateState {
                    it.copy(destinationLocation = intent.latLng, activeSearchType = null)
                        .clearDestinationSearch()
                        .clearStartSearch()
                }
                if (_state.value.startLocation != null && _state.value.destinationLocation != null) {
                    tryCreateRoute()
                }
            }

            is MapIntent.OnFetchPlaceForStart -> {
                _state.updateState {
                    it.copy(
                        startQuery = intent.name,
                        activeSearchType = null
                    ).clearStartSearch()
                }
                fetchPlaceForStart(intent.placeId)
            }

            is MapIntent.OnFetchPlaceForDestination -> {
                _state.updateState {
                    it.copy(
                        destinationQuery = intent.name,
                        activeSearchType = null
                    ).clearDestinationSearch()
                }
                fetchPlaceForDestination(intent.placeId)
            }

            is MapIntent.OnAddGeofence -> {
                addGeofence(intent.latLng)
            }

            is MapIntent.OnRemoveGeofence -> {
                removeGeofence(intent.id)
            }


            is MapIntent.OnStartNavigation -> {
                if (!tryCreateRoute()) {
                    viewModelScope.launch {
                        _errorEvents.emit(MapUiError.Generic("Select start and destination"))
                    }
                    return
                }
                _state.updateState { it.copy(isNavigationMode = true) }
                viewModelScope.launch {
                    _uiEvents.emit(MapUiEvent.StartTracking)
                }
            }

            is MapIntent.OnStopNavigation -> {
                _enteredGeofenceIds.clear()
                locationJob?.cancel()
                locationJob = null
                isLocationUpdatesStarted = false
                _state.updateState {
                    it.copy(
                        routePoints = emptyList(),
                        isNavigationMode = false,
                        startQuery = "",
                        destinationQuery = "",
                        startLocation = null,
                        activeSearchType = null,
                        destinationLocation = null
                    ).clearStartSearch().clearDestinationSearch()
                }
                viewModelScope.launch {
                    _uiEvents.emit(MapUiEvent.StopTracking)
                }
            }


        }
    }

    private fun syncManager(geofences: List<Geofence>) {
        geofenceManager.clearAllGeofences()
        geofences.forEach { geofenceManager.addGeofence(it) }
    }

    private fun tryCreateRoute(): Boolean {
        val start = _state.value.startLocation
        val end = _state.value.destinationLocation

        return if (start != null && end != null) {
            setRoute(start, end)
            true
        } else {
            false
        }
    }

    private fun setRoute(start: LatLng, end: LatLng) {
        viewModelScope.launch {
            val route = getRouteUseCase(start, end)

            if (route.isEmpty()) {
                _errorEvents.emit(MapUiError.Generic("No route found"))
                return@launch
            }

            _state.updateState {
                it.copy(routePoints = route)
            }

//            _uiEvents.emit(MapUiEvent.StartTracking)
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

                    if (!_state.value.isNavigationMode) {
                        locationJob?.cancel()
                        locationJob = null
                        isLocationUpdatesStarted = false
                    }
                }

                syncManager(geofences)
            }
        }
    }

    private fun startLocationUpdates() {
        if (isLocationUpdatesStarted) return
        isLocationUpdatesStarted = true

        locationJob?.cancel()

        locationJob = viewModelScope.launch {
            locationProvider.getLocationUpdates()
                .collectLatest { result ->

                    val currentState = _state.value

                    // 🔥 Stop updates completely if not needed
                    if (!currentState.isNavigationMode && currentState.geofences.isEmpty()) {
                        locationJob?.cancel()
                        isLocationUpdatesStarted = false
                        return@collectLatest
                    }

                    when (result) {
                        is LocationResult.Success -> {
                            handleLocationUpdate(result.location)
                        }

                        LocationResult.PermissionDenied -> {
                            _errorEvents.emit(MapUiError.PermissionDenied)
                        }

                        LocationResult.Unavailable -> {
                            // ignore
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
            it.copy(userLocation = location.toLatLng())
        }

        // 2️⃣ 🔥 Trim route using UseCase, but only in navigation mode
        val currentState = _state.value
        val currentRoute = currentState.routePoints

        // Only trim route during navigation mode
        if (currentState.isNavigationMode && currentRoute.isNotEmpty()) {
            val trimmedRoute = trimRouteUseCase.execute(location, currentRoute)

            if (trimmedRoute != currentRoute) {
                _state.updateState {
                    it.copy(routePoints = trimmedRoute)
                }
            }
        }

        // Check geofences
        checkGeofenceUseCase.execute(
            location,
            _state.value.geofences,
            _enteredGeofenceIds
        ).forEach {
            _uiEvents.emit(MapUiEvent.GeofenceEntered(it.id))
        }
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

    private fun removeGeofence(id: String) {
        viewModelScope.launch {
            deleteGeofenceUseCase.invoke(id)

            _state.updateState {
                it.copy(geofences = it.geofences.filterNot { gf -> gf.id == id })
            }

            _enteredGeofenceIds.remove(id)

            if (_state.value.geofences.isEmpty()) {
                _uiEvents.emit(MapUiEvent.StopGeofenceWorker)
            }
        }
    }

    private fun observeSearchQuery() {
        viewModelScope.launch {
            state
                .map { state ->
                    when (state.activeSearchType) {
                        SearchType.START -> state.startQuery
                        SearchType.DESTINATION -> state.destinationQuery
                        else -> ""
                    }
                }
                .debounce(500)
                .distinctUntilChanged()
                .collectLatest { query ->

                    // ✅ Handle blank FIRST
                    if (query.isBlank()) {
                        _state.updateState {
                            when (it.activeSearchType) {
                                SearchType.START -> it.copy(startSearchResults = emptyList())
                                SearchType.DESTINATION -> it.copy(destinationSearchResults = emptyList())
                                else -> it
                            }
                        }
                        return@collectLatest
                    }

                    // ✅ Then length check
                    if (query.length < 3) return@collectLatest

                    val results = getSearchedPlacesUseCase(query)

                    _state.updateState {
                        when (it.activeSearchType) {
                            SearchType.START -> it.copy(startSearchResults = results)
                                .clearDestinationSearch()

                            SearchType.DESTINATION -> it.copy(destinationSearchResults = results)
                                .clearStartSearch()

                            else -> it
                        }
                    }
                }
        }
    }

    private fun fetchPlaceForStart(placeId: String) {
        fetchPlace(placeId) { location ->
            _state.updateState {
                it.copy(startLocation = location).clearStartSearch()
            }

            tryCreateRoute()
        }
    }

    private fun fetchPlaceForDestination(placeId: String) {
        fetchPlace(placeId) { location ->

            _state.updateState {
                it.copy(destinationLocation = location).clearDestinationSearch()
            }

            tryCreateRoute()
        }
    }

    private fun fetchPlace(placeId: String, onSuccess: (LatLng) -> Unit) {
        viewModelScope.launch {
            try {
                val latLng = getPlaceLatLngUseCase(placeId)
                latLng?.let { onSuccess(it) }
            } catch (e: Exception) {
                _errorEvents.emit(MapUiError.Generic("Failed to fetch location $e"))
            }
        }
    }
}
