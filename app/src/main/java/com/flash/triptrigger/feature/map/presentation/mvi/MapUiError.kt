package com.flash.triptrigger.feature.map.presentation.mvi

sealed class MapUiError {

    object PermissionDenied : MapUiError()

    object LocationUnavailable : MapUiError()

    data class Generic(val message: String) : MapUiError()
}