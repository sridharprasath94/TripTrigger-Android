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
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompletePrediction

@Composable
fun SearchBar(
    modifier: Modifier = Modifier,
    hint: String,
    initialText: String = "",
    enabled: Boolean = true,
    onQueryChanged: (String) -> Unit,
    predictions: List<AutocompletePrediction>,
    onPlaceSelected: (LatLng, String) -> Unit
) {
    var query by remember(initialText) { mutableStateOf(initialText) }

    Column(modifier = modifier) {

        OutlinedTextField(
            value = query,
            onValueChange = { text ->
                query = text
                onQueryChanged(text)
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

                        onPlaceSelected(
                            LatLng(0.0, 0.0), // placeholder, actual fetch should be done in ViewModel
                            prediction.getFullText(null).toString()
                        )

                        // Clear predictions and update query as before
                        // Note: query is updated here to prediction text
                        // predictions list is managed outside now
                        query = prediction.getFullText(null).toString()
                    }
                    .padding(12.dp)
            )
        }
    }
}