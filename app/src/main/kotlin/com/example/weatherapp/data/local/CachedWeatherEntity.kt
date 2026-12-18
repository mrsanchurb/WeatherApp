package com.example.weatherapp.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "cached_weather")
data class CachedWeatherEntity(
  @PrimaryKey
  val cacheKey: Int = SINGLETON_KEY,
  val cityId: Long,
  val cityName: String,
  val latitude: Double,
  val longitude: Double,
  val country: String?,
  val countryCode: String?,
  val admin1: String?,
  val timezone: String,
  val currentTime: String,
  val currentTemperature: Double,
  val currentWeatherCode: Int,
  val dailyForecastJson: String,
  val lastUpdatedMillis: Long,
) {
  companion object {
    const val SINGLETON_KEY = 1
  }
}

@Serializable
data class CachedDailyRow(
  val date: String,
  val maxTemperatureCelsius: Double,
  val minTemperatureCelsius: Double,
  val weatherCode: Int,
)
