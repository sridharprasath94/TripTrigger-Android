package com.flash.triptrigger.feature.map.usecase

import com.flash.triptrigger.core.location.domain.repository.RouteRepository
import com.google.android.gms.maps.model.LatLng
import javax.inject.Inject

class GetRouteUseCase @Inject constructor(
    private val routeRepository: RouteRepository
) {
    suspend operator fun invoke(start: LatLng, end: LatLng): List<LatLng> {
        return routeRepository.getRoutePoints(start, end)
    }
}