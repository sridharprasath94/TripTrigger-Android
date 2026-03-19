package com.flash.triptrigger.feature.map.presentation.mvi

sealed class MapEffect {

    data class ShowMessage(val message: String) : MapEffect()
}