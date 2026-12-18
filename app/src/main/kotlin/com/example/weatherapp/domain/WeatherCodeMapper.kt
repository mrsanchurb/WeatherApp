package com.example.weatherapp.domain

object WeatherCodeMapper {
  const val ICON_CLEAR = "ic_weather_clear"
  const val ICON_CLOUDY = "ic_weather_cloudy"
  const val ICON_FOG = "ic_weather_fog"
  const val ICON_DRIZZLE = "ic_weather_drizzle"
  const val ICON_RAIN = "ic_weather_rain"
  const val ICON_SNOW = "ic_weather_snow"
  const val ICON_SHOWERS = "ic_weather_showers"
  const val ICON_THUNDER = "ic_weather_thunder"
  const val ICON_THUNDER_HAIL = "ic_weather_thunder_hail"
  const val ICON_UNKNOWN = "ic_weather_unknown"

  const val UNKNOWN_CODE = -1

  fun map(code: Int?): WeatherCondition {
    val resolvedCode = code ?: UNKNOWN_CODE
    return when (resolvedCode) {
      0 -> WeatherCondition(resolvedCode, "Clear / Sunny", ICON_CLEAR)
      1 -> WeatherCondition(resolvedCode, "Mainly clear", ICON_CLOUDY)
      2 -> WeatherCondition(resolvedCode, "Partly cloudy", ICON_CLOUDY)
      3 -> WeatherCondition(resolvedCode, "Overcast", ICON_CLOUDY)
      45 -> WeatherCondition(resolvedCode, "Fog", ICON_FOG)
      48 -> WeatherCondition(resolvedCode, "Depositing rime fog", ICON_FOG)
      51, 53, 55 -> WeatherCondition(resolvedCode, "Drizzle", ICON_DRIZZLE)
      61, 63, 65 -> WeatherCondition(resolvedCode, "Rain", ICON_RAIN)
      71, 73, 75 -> WeatherCondition(resolvedCode, "Snow fall", ICON_SNOW)
      80, 81, 82 -> WeatherCondition(resolvedCode, "Rain showers", ICON_SHOWERS)
      95 -> WeatherCondition(resolvedCode, "Thunderstorm", ICON_THUNDER)
      96, 99 -> WeatherCondition(resolvedCode, "Thunderstorm with hail", ICON_THUNDER_HAIL)
      else -> WeatherCondition(resolvedCode, "Unknown conditions", ICON_UNKNOWN)
    }
  }
}
