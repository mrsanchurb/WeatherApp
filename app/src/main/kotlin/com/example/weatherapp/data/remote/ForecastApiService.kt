package com.example.weatherapp.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface ForecastApiService {
  @GET("v1/forecast")
  suspend fun getForecast(
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("current") current: String = DEFAULT_CURRENT_FIELDS,
    @Query("daily") daily: String = DEFAULT_DAILY_FIELDS,
    @Query("forecast_days") forecastDays: Int = DEFAULT_FORECAST_DAYS,
    @Query("timezone") timezone: String = DEFAULT_TIMEZONE,
  ): ForecastResponseDto

  companion object {
    const val BASE_URL = "https://api.open-meteo.com/"
    const val DEFAULT_CURRENT_FIELDS = "temperature_2m,weather_code"
    const val DEFAULT_DAILY_FIELDS = "temperature_2m_max,temperature_2m_min,weather_code"
    const val DEFAULT_FORECAST_DAYS = 7
    const val DEFAULT_TIMEZONE = "auto"
  }
}
