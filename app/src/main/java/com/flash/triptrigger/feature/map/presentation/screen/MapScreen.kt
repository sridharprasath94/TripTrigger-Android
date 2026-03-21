package com.flash.triptrigger.feature.map.presentation.screen

import android.location.Location
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.flash.triptrigger.core.notification.NotificationHelper
import com.flash.triptrigger.feature.map.presentation.MapViewModel
import com.flash.triptrigger.feature.map.presentation.SearchType
import com.flash.triptrigger.feature.map.presentation.components.SearchBar
import com.flash.triptrigger.feature.map.presentation.mvi.MapIntent
import com.flash.triptrigger.feature.map.presentation.mvi.MapUiState
import com.flash.triptrigger.feature.map.presentation.permission.HandlePermissions
import com.flash.triptrigger.feature.map.presentation.sideeffects.HandleMapSideEffects
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import kotlin.Boolean
import kotlin.Unit

@Composable
fun MapScreen(
    viewModel: MapViewModel = hiltViewModel()
) {

    val state by viewModel.state.collectAsStateWithLifecycle()
    val cameraPositionState = rememberCameraPositionState()
    val scope = rememberCoroutineScope()
    var isInitialCameraMoveDone by rememberSaveable { mutableStateOf(false) }
    var hasLocationPermission by rememberSaveable { mutableStateOf(false) }
    var hasNotificationPermission by rememberSaveable { mutableStateOf(false) }
    var isEditingStart by rememberSaveable { mutableStateOf(false) }
    var startLocationLabel by rememberSaveable { mutableStateOf("") }
    var isNavigationMode by rememberSaveable { mutableStateOf(false) }
    var destinationText by rememberSaveable { mutableStateOf("") }

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val notificationHelper = remember { NotificationHelper(context) }

    HandlePermissions(
        context = context,
        onLocationResult = { hasLocationPermission = it },
        onNotificationResult = { hasNotificationPermission = it }
    )

    HandleMapSideEffects(
        viewModel = viewModel,
        snackbarHostState = snackbarHostState,
        notificationHelper = notificationHelper,
        hasNotificationPermission = { hasNotificationPermission }
    )

    // Trigger initial load
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.processIntent(MapIntent.OnLoadMap)
        }
    }

    // Handle initial camera move and setting start location with a single LaunchedEffect
    LaunchedEffect(state.userLocation) {
        state.userLocation?.let {
            if (!isInitialCameraMoveDone) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(it, 14f)
                )
                isInitialCameraMoveDone = true
            }

            if (state.startLocation == null) {
                viewModel.processIntent(MapIntent.OnStartLocationSelected(it))
            }
        }
    }

    // Animate to destination location only if not in navigation mode
    LaunchedEffect(state.startLocation, isNavigationMode) {
        if (!isNavigationMode && state.startLocation != state.userLocation) {
            state.startLocation?.let { destination ->
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(destination, 16f)
                )
            }
        }
    }

    // Animate to destination location only if not in navigation mode
    LaunchedEffect(state.destinationLocation, isNavigationMode) {
        if (!isNavigationMode) {
            state.destinationLocation?.let { destination ->
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(destination, 16f)
                )
            }
        }
    }

    LaunchedEffect(state.routePoints) {
        if (state.routePoints.isNotEmpty()) {

            val boundsBuilder = LatLngBounds.Builder()
            state.routePoints.forEach { boundsBuilder.include(it) }

            val bounds = boundsBuilder.build()

            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngBounds(bounds, 100)
            )
        }
    }

    if (!hasLocationPermission) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        return
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { paddingValues ->

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            if (!isNavigationMode) {
                TopSearchLocationBar(
                    state = state,
                    isEditingStartLocation = isEditingStart,
                    startLocationLabel = startLocationLabel,
                    destinationText = destinationText,
                    onStartLocationEdit = {
                        isEditingStart = it
                    },
                    onSearchStart = { query ->
                        viewModel.processIntent(
                            MapIntent.OnSearchQueryChanged(
                                query,
                                SearchType.START
                            )
                        )
                    },
                    onSearchDestination = { query ->
                        destinationText = query
                        viewModel.processIntent(
                            MapIntent.OnSearchQueryChanged(
                                query,
                                SearchType.DESTINATION
                            )
                        )
                    },
                    onStartPlaceSelected = { placeId, name ->
                        viewModel.processIntent(MapIntent.OnFetchPlaceForStart(placeId))
                        startLocationLabel = name
                    },
                    onDestinationPlaceSelected = { placeId, name ->
                        Log.d("MapScreen", "Destination place id $placeId")
                        destinationText = name
                        viewModel.processIntent(MapIntent.OnFetchPlaceForDestination(placeId))
                    },
                    onCurrentLocationClick = {
                        state.userLocation?.let {
                            viewModel.processIntent(MapIntent.OnStartLocationSelected(it))
                            startLocationLabel = "Your Location"
                            isEditingStart = false
                            scope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(it, 16f)
                                )
                            }
                        }
                    },
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                MapContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    state = state,
                    cameraPositionState = cameraPositionState,
                    hasLocationPermission = hasLocationPermission,
                    onMapClick = { latLng ->
                        viewModel.processIntent(MapIntent.OnMapClick(latLng))
                    },
                    onRemoveGeofence = { id ->
                        viewModel.processIntent(MapIntent.OnRemoveGeofence(id))
                    },
                    isNavigationMode = isNavigationMode
                )

                if (state.routePoints.isNotEmpty() && !isNavigationMode) {
                    FloatingActionButton(
                        onClick = {
                            viewModel.processIntent(MapIntent.OnClearRoute)
                            startLocationLabel = ""
                            isEditingStart = false
                            destinationText = ""
                        },
                        containerColor = Color.White.copy(alpha = 0.8f),
                        contentColor = Color.Black,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.startLocation != null && state.destinationLocation != null) {
                NavigationButton(
                    isNavigationMode = isNavigationMode,
                    state = state,
                    cameraPositionState = cameraPositionState,
                    scope = scope,
                    onStartNavigation = {
                        viewModel.processIntent(MapIntent.OnFetchRoute)
                        viewModel.processIntent(MapIntent.OnStartTracking)
                        isNavigationMode = true
                    },
                    onStopNavigation = {
                        isNavigationMode = false
                        viewModel.processIntent(MapIntent.OnClearRoute)
                        startLocationLabel = ""
                        isEditingStart = false
                    }
                )
            }

        }

    }
}

@Composable
private fun NavigationButton(
    isNavigationMode: Boolean,
    state: MapUiState,
    cameraPositionState: CameraPositionState,
    scope: kotlinx.coroutines.CoroutineScope,
    onStartNavigation: () -> Unit,
    onStopNavigation: () -> Unit
) {
    Button(
        onClick = {
            onStartNavigation()

            state.startLocation?.let { start ->
                scope.launch {
                    val bearing = if (state.routePoints.size >= 2) {
                        val startPoint = state.routePoints[0]
                        val nextPoint = state.routePoints[1]
                        val results = FloatArray(2)
                        Location.distanceBetween(
                            startPoint.latitude,
                            startPoint.longitude,
                            nextPoint.latitude,
                            nextPoint.longitude,
                            results
                        )
                        results[1]
                    } else {
                        0f
                    }

                    val cameraPosition = CameraPosition.Builder()
                        .target(start)
                        .zoom(17f)
                        .tilt(67f)
                        .bearing(bearing)
                        .build()

                    cameraPositionState.animate(
                        CameraUpdateFactory.newCameraPosition(cameraPosition)
                    )
                }
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isNavigationMode) {
                    Icon(
                        imageVector = Icons.Default.DirectionsCar,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(if (isNavigationMode) "Navigating" else "Start Navigation")
            }

            if (isNavigationMode) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Stop Navigation",
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                        .size(20.dp)
                        .clickable {
                            onStopNavigation()

                            scope.launch {
                                state.startLocation?.let {
                                    cameraPositionState.animate(
                                        CameraUpdateFactory.newLatLngZoom(it, 14f)
                                    )
                                }
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun TopSearchLocationBar(
    state: MapUiState,
    isEditingStartLocation: Boolean,
    startLocationLabel: String,
    destinationText: String,
    onStartLocationEdit: (Boolean) -> Unit,
    onSearchStart: (String) -> Unit,
    onSearchDestination: (String) -> Unit,
    onStartPlaceSelected: (String, String) -> Unit,
    onDestinationPlaceSelected: (String, String) -> Unit,
    onCurrentLocationClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(12.dp)) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = null,
                    tint = if (state.userLocation != null) Color(0xFF1E88E5) else Color.Gray,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onCurrentLocationClick() }
                )

                Spacer(modifier = Modifier.width(8.dp))

                SearchBar(
                    hint = "Your location",
                    text = when {
                        state.startLocation != state.userLocation -> startLocationLabel
                        else -> ""
                    },
                    enabled = isEditingStartLocation,
                    onQueryChanged = onSearchStart,
                    predictions = state.startSearchResults,
                    onPlaceSelected = onStartPlaceSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isEditingStartLocation) {
                                onStartLocationEdit(true)
                            }
                        }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Place,
                    contentDescription = null,
                    tint = Color(0xFF1E88E5),
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                SearchBar(
                    hint = "Where to?",
                    text = destinationText,
                    onQueryChanged = onSearchDestination,
                    predictions = state.destinationSearchResults,
                    onPlaceSelected = onDestinationPlaceSelected
                )
            }
        }
    }
}