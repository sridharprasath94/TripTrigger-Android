package com.flash.triptrigger.core.location.data.remote.api

import com.flash.triptrigger.core.location.data.remote.dto.DirectionsResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface DirectionsApiService {
    @GET("maps/api/directions/json")
    suspend fun getRoute(
        @Query("origin") origin: String,       // "lat,lng"
        @Query("destination") destination: String,
        @Query("key") apiKey: String
    ): DirectionsResponseDto
}