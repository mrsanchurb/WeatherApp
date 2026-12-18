package com.example.weatherapp.domain

sealed interface WeatherResult<out T> {
  data class Success<T>(val data: T) : WeatherResult<T>

  data class Error(
    val message: String,
    val cause: Throwable? = null,
  ) : WeatherResult<Nothing>
}
