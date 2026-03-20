package com.flash.triptrigger.core.location.domain.model

import com.google.android.gms.maps.model.LatLng

data class RouteInfo(
    val points: List<LatLng>
)