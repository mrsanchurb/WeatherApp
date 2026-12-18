package com.example.weatherapp.data.remote

import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object OpenMeteoClient {
  private const val TIMEOUT_SECONDS = 15L
  private val jsonMediaType = "application/json; charset=UTF8".toMediaType()

  val json: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    explicitNulls = false
  }

  private val okHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
      .build()
  }

  val geocodingApi: GeocodingApiService by lazy {
    createRetrofit(GeocodingApiService.BASE_URL).create(GeocodingApiService::class.java)
  }

  val forecastApi: ForecastApiService by lazy {
    createRetrofit(ForecastApiService.BASE_URL).create(ForecastApiService::class.java)
  }

  private fun createRetrofit(baseUrl: String): Retrofit =
    Retrofit.Builder()
      .baseUrl(baseUrl)
      .client(okHttpClient)
      .addConverterFactory(json.asConverterFactory(jsonMediaType))
      .build()
}
