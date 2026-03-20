package com.flash.triptrigger.feature.map.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest

@Composable
fun SearchBar(
    modifier: Modifier = Modifier,
    hint: String,
    initialText: String = "",
    enabled: Boolean = true,
    onPlaceSelected: (LatLng, String) -> Unit
) {
    val context = LocalContext.current
    val placesClient = remember { Places.createClient(context) }

    var query by remember(initialText) { mutableStateOf(initialText) }
    var predictions by remember { mutableStateOf(listOf<AutocompletePrediction>()) }

    Column(modifier = modifier) {

        OutlinedTextField(
            value = query,
            onValueChange = { text ->
                query = text

                if (text.length > 2) {
                    val request = FindAutocompletePredictionsRequest.builder()
                        .setQuery(text)
                        .build()

                    placesClient.findAutocompletePredictions(request)
                        .addOnSuccessListener {
                            predictions = it.autocompletePredictions
                        }
                } else {
                    predictions = emptyList()
                }
            },
            label = { Text(hint) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled
        )

        predictions.forEach { prediction ->
            Text(
                text = prediction.getFullText(null).toString(),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {

                        val placeRequest = FetchPlaceRequest.builder(
                            prediction.placeId,
                            listOf(Place.Field.LAT_LNG)
                        ).build()

                        placesClient.fetchPlace(placeRequest)
                            .addOnSuccessListener { response ->
                                response.place.latLng?.let {
                                    onPlaceSelected(it, prediction.getFullText(null).toString())
                                }
                            }

                        predictions = emptyList()
                        query = prediction.getFullText(null).toString()
                    }
                    .padding(12.dp)
            )
        }
    }
}