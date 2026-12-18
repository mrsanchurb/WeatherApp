package com.example.weatherapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodeMapperTest {
  @Test
  fun mapsAllContractWmoCodesToExpectedLabelsAndIconKeys() {
    assertEquals(WeatherCondition(0, "Clear / Sunny", "ic_weather_clear"), WeatherCodeMapper.map(0))
    assertEquals(WeatherCondition(1, "Mainly clear", "ic_weather_cloudy"), WeatherCodeMapper.map(1))
    assertEquals(WeatherCondition(2, "Partly cloudy", "ic_weather_cloudy"), WeatherCodeMapper.map(2))
    assertEquals(WeatherCondition(3, "Overcast", "ic_weather_cloudy"), WeatherCodeMapper.map(3))
    assertEquals(WeatherCondition(45, "Fog", "ic_weather_fog"), WeatherCodeMapper.map(45))
    assertEquals(
      WeatherCondition(48, "Depositing rime fog", "ic_weather_fog"),
      WeatherCodeMapper.map(48),
    )

    for (code in listOf(51, 53, 55)) {
      assertEquals(WeatherCondition(code, "Drizzle", "ic_weather_drizzle"), WeatherCodeMapper.map(code))
    }
    for (code in listOf(61, 63, 65)) {
      assertEquals(WeatherCondition(code, "Rain", "ic_weather_rain"), WeatherCodeMapper.map(code))
    }
    for (code in listOf(71, 73, 75)) {
      assertEquals(WeatherCondition(code, "Snow fall", "ic_weather_snow"), WeatherCodeMapper.map(code))
    }
    for (code in listOf(80, 81, 82)) {
      assertEquals(
        WeatherCondition(code, "Rain showers", "ic_weather_showers"),
        WeatherCodeMapper.map(code),
      )
    }

    assertEquals(
      WeatherCondition(95, "Thunderstorm", "ic_weather_thunder"),
      WeatherCodeMapper.map(95),
    )
    for (code in listOf(96, 99)) {
      assertEquals(
        WeatherCondition(code, "Thunderstorm with hail", "ic_weather_thunder_hail"),
        WeatherCodeMapper.map(code),
      )
    }
  }

  @Test
  fun mapsUnknownAndNullCodesToUnknownCondition() {
    assertEquals(
      WeatherCondition(999, "Unknown conditions", "ic_weather_unknown"),
      WeatherCodeMapper.map(999),
    )
    assertEquals(
      WeatherCondition(WeatherCodeMapper.UNKNOWN_CODE, "Unknown conditions", "ic_weather_unknown"),
      WeatherCodeMapper.map(null),
    )
  }
}
