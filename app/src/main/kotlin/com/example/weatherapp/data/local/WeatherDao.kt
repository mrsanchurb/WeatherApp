package com.example.weatherapp.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {
  @Query("SELECT * FROM cached_weather WHERE cacheKey = ${CachedWeatherEntity.SINGLETON_KEY} LIMIT 1")
  suspend fun getCachedWeather(): CachedWeatherEntity?

  @Query("SELECT * FROM cached_weather WHERE cacheKey = ${CachedWeatherEntity.SINGLETON_KEY} LIMIT 1")
  fun observeCachedWeather(): Flow<CachedWeatherEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertCachedWeather(entity: CachedWeatherEntity)

  @Query("DELETE FROM cached_weather")
  suspend fun clearCache()
}
