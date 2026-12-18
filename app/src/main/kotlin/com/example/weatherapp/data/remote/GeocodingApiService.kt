package com.example.weatherapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface GeocodingApiService {
  @GET("v1/search")
  suspend fun searchCities(
    @Query("name") name: String,
    @Query("count") count: Int = DEFAULT_RESULT_COUNT,
    @Query("language") language: String = DEFAULT_LANGUAGE,
  ): GeocodingResponseDto

  companion object {
    const val BASE_URL = "https://geocoding-api.open-meteo.com/"
    const val DEFAULT_RESULT_COUNT = 10
    const val DEFAULT_LANGUAGE = "en"
  }
}
