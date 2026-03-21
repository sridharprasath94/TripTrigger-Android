package com.flash.triptrigger.feature.map.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.android.libraries.places.api.model.AutocompletePrediction

@Composable
fun SearchBar(
    modifier: Modifier = Modifier,
    hint: String,
    initialText: String = "",
    enabled: Boolean = true,
    onQueryChanged: (String) -> Unit,
    predictions: List<AutocompletePrediction>,
    onPlaceSelected: (String, String) -> Unit
) {
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0)
            )
        )
    }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = modifier) {

        OutlinedTextField(
            value = query,
            onValueChange = { newValue ->
                query = newValue
                onQueryChanged(newValue.text)
            },
            label = { Text(hint) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            readOnly = !enabled
        )

        LaunchedEffect(initialText) {
            if (!enabled && initialText.isNotEmpty()) {
                query = TextFieldValue(
                    text = initialText,
                    selection = TextRange(0)
                )
            }
        }

        if (predictions.isNotEmpty()) {
            LazyColumn {
                items(predictions) { prediction ->
                    val text = prediction.getFullText(null).toString()
                    Text(
                        text = text,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPlaceSelected(
                                    prediction.placeId,
                                    text
                                )

                                query = TextFieldValue(
                                    text = text,
                                    selection = TextRange(0)
                                )

                                keyboardController?.hide()
                                focusManager.clearFocus()
                            }
                            .padding(12.dp)
                    )
                }
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
private fun SearchBarPreview() {
    val dummyPredictions = listOf<AutocompletePrediction>()

    SearchBar(
        hint = "Search location",
        initialText = "Berlin",
        enabled = true,
        onQueryChanged = {},
        predictions = dummyPredictions,
        onPlaceSelected = { _, _ -> }
    )
}