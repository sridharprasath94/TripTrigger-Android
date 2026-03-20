package com.flash.triptrigger.core.location.data.repository

import android.content.Context
import com.flash.triptrigger.core.location.domain.repository.PlacesRepository
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject

class PlacesRepositoryImpl @Inject constructor(
    context: Context
) : PlacesRepository {

    private val placesClient = Places.createClient(context)

    override suspend fun searchPlaces(query: String): List<AutocompletePrediction> {
        return suspendCancellableCoroutine { continuation ->

            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .build()

            placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener { response ->
                    continuation.resume(response.autocompletePredictions, null)
                }
                .addOnFailureListener { exception ->
                    continuation.resume(emptyList(), null)
                }
        }
    }
}