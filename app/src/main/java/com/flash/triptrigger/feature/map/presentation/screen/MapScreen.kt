package com.flash.triptrigger.feature.map.presentation.screen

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
import com.flash.triptrigger.feature.map.presentation.permission.HandlePermissions
import com.flash.triptrigger.feature.map.presentation.sideeffects.HandleMapSideEffects
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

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
    var startLocationLabel by rememberSaveable { mutableStateOf("Your location") }
    var isNavigationMode by rememberSaveable { mutableStateOf(false) }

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

    val userLocation = state.userLocation

    // Handle initial camera move and setting start location with a single LaunchedEffect
    LaunchedEffect(userLocation) {
        userLocation?.let {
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
    LaunchedEffect(state.destinationLocation, state.destinationQuery, isNavigationMode) {
        if (!isNavigationMode) {
            state.destinationLocation?.let { destination ->
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(destination, 16f)
                )
            }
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
                                imageVector = if (isNavigationMode) Icons.Default.DirectionsCar else Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = if (state.userLocation != null) Color(0xFF1E88E5) else Color.Gray,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        state.userLocation?.let {
                                            viewModel.processIntent(
                                                MapIntent.OnStartLocationSelected(
                                                    it
                                                )
                                            )
                                            startLocationLabel = "Your location"
                                            isEditingStart = false

                                            scope.launch {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(it, 16f)
                                                )
                                            }
                                        }
                                    }
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            SearchBar(
                                hint = "Your location",
                                initialText = when {
                                    isEditingStart -> ""
                                    state.startLocation != null -> startLocationLabel
                                    state.userLocation != null -> "Your location"
                                    else -> ""
                                },
                                enabled = isEditingStart || state.userLocation == null,
                                onQueryChanged = { query ->
                                    viewModel.processIntent(
                                        MapIntent.OnSearchQueryChanged(
                                            query,
                                            SearchType.START
                                        )
                                    )
                                },
                                predictions = state.startSearchResults,
                                onPlaceSelected = { placeId, name ->
                                    viewModel.processIntent(MapIntent.OnFetchPlaceForStart(placeId))
                                    startLocationLabel = name
                                    isEditingStart = false
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!isEditingStart) {
                                            isEditingStart = true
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
                                tint = Color(0xFF1E88E5), // Google blue
                                modifier = Modifier.size(20.dp)
                            )


                            Spacer(modifier = Modifier.width(8.dp))

                            SearchBar(
                                hint = "Where to?",
                                onQueryChanged = { query ->
                                    viewModel.processIntent(
                                        MapIntent.OnSearchQueryChanged(
                                            query,
                                            SearchType.DESTINATION
                                        )
                                    )
                                },
                                predictions = state.destinationSearchResults,
                                onPlaceSelected = { placeId, _ ->
                                    viewModel.processIntent(
                                        MapIntent.OnFetchPlaceForDestination(
                                            placeId
                                        )
                                    )
                                }
                            )
                        }

                    }
                }
            }

            // 🗺️ Map fills remaining space
            MapContent(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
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

            Spacer(modifier = Modifier.height(8.dp))

            if (state.startLocation != null && state.destinationLocation != null) {
                Button(
                    onClick = {
                        viewModel.processIntent(MapIntent.OnFetchRoute)
                        viewModel.processIntent(MapIntent.OnStartTracking)
                        isNavigationMode = true

                        state.startLocation?.let { start ->
                            scope.launch {
                                val bearing = if (state.routePoints.size >= 2) {
                                    val startPoint = state.routePoints[0]
                                    val nextPoint = state.routePoints[1]
                                    val results = FloatArray(2)
                                    android.location.Location.distanceBetween(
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                                        isNavigationMode = false

                                        // Clear route + destination
                                        viewModel.processIntent(MapIntent.OnClearRoute)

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
        }

    }
}