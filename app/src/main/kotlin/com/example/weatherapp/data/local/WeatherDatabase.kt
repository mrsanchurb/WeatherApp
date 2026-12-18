package com.example.weatherapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [CachedWeatherEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class WeatherDatabase : RoomDatabase() {
  abstract fun weatherDao(): WeatherDao

  companion object {
    private const val DATABASE_NAME = "weather_app.db"

    @Volatile
    private var instance: WeatherDatabase? = null

    fun getInstance(context: Context): WeatherDatabase =
      instance ?: synchronized(this) {
        instance ?: Room.databaseBuilder(
          context.applicationContext,
          WeatherDatabase::class.java,
          DATABASE_NAME,
        ).build().also { instance = it }
      }
  }
}
