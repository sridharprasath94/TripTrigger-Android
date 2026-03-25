package com.flash.triptrigger.core.location.data.repository

import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

class PlacesRepositoryImpl @Inject constructor(
    private val placesClient: PlacesClient
) : PlacesRepository {
    override suspend fun searchPlaces(query: String): List<AutocompletePrediction> {
        return suspendCancellableCoroutine { continuation ->

            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .build()

            placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener { response ->
                    continuation.resume(response.autocompletePredictions)
                }
                .addOnFailureListener { _ ->
                    continuation.resume(emptyList())
                }
        }
    }

    override suspend fun getPlaceLatLng(placeId: String): LatLng? {
        return suspendCancellableCoroutine { continuation ->
            val request = FetchPlaceRequest.builder(
                placeId,
                listOf(Place.Field.LOCATION)
            ).build()

            placesClient.fetchPlace(request)
                .addOnSuccessListener { response ->
                    val latLng = response.place.location
                    continuation.resume(latLng)
                }
                .addOnFailureListener { _ ->
                    continuation.resume(null)
                }
        }
    }
}