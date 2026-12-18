package com.example.weatherapp.ui

import androidx.annotation.DrawableRes
import com.example.weatherapp.R
import com.example.weatherapp.domain.WeatherCodeMapper

@DrawableRes
fun weatherIconRes(iconKey: String): Int =
  when (iconKey) {
    WeatherCodeMapper.ICON_CLEAR -> R.drawable.ic_weather_clear
    WeatherCodeMapper.ICON_CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherCodeMapper.ICON_FOG -> R.drawable.ic_weather_fog
    WeatherCodeMapper.ICON_DRIZZLE -> R.drawable.ic_weather_drizzle
    WeatherCodeMapper.ICON_RAIN -> R.drawable.ic_weather_rain
    WeatherCodeMapper.ICON_SNOW -> R.drawable.ic_weather_snow
    WeatherCodeMapper.ICON_SHOWERS -> R.drawable.ic_weather_showers
    WeatherCodeMapper.ICON_THUNDER -> R.drawable.ic_weather_thunder
    WeatherCodeMapper.ICON_THUNDER_HAIL -> R.drawable.ic_weather_thunder_hail
    else -> R.drawable.ic_weather_unknown
  }
