package com.example.weatherapp.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ForecastResponseDto(
  val latitude: Double? = null,
  val longitude: Double? = null,
  val timezone: String? = null,
  val current: CurrentWeatherDto? = null,
  val daily: DailyForecastDto? = null,
)

@Serializable
data class CurrentWeatherDto(
  val time: String? = null,
  @SerialName("temperature_2m")
  val temperature2m: Double? = null,
  @SerialName("weather_code")
  val weatherCode: Int? = null,
)

@Serializable
data class DailyForecastDto(
  val time: List<String>? = null,
  @SerialName("temperature_2m_max")
  val temperature2mMax: List<Double>? = null,
  @SerialName("temperature_2m_min")
  val temperature2mMin: List<Double>? = null,
  @SerialName("weather_code")
  val weatherCode: List<Int>? = null,
)
