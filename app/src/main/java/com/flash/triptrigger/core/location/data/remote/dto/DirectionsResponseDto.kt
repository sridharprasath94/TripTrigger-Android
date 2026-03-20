package com.flash.triptrigger.core.location.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DirectionsResponseDto(
    val routes: List<Route>
)

data class Route(
    @SerializedName("overview_polyline")
    val overviewPolyline: OverviewPolyline
)

data class OverviewPolyline(
    val points: String
)