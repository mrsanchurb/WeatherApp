package com.example.weatherapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DailyForecastBuilderTest {
  @Test
  fun buildsDailyRowsWhenArrayLengthsMatch() {
    val result = DailyForecastBuilder.build(
      dates = listOf("2026-12-17", "2026-12-18"),
      maxTemperatures = listOf(18.5, 20.0),
      minTemperatures = listOf(9.2, 11.4),
      weatherCodes = listOf(0, 61),
    )

    assertEquals(2, result.size)
    assertEquals("2026-12-17", result[0].date)
    assertEquals(18.5, result[0].maxTemperatureCelsius, 0.001)
    assertEquals(9.2, result[0].minTemperatureCelsius, 0.001)
    assertEquals("ic_weather_clear", result[0].condition.iconKey)
    assertEquals("ic_weather_rain", result[1].condition.iconKey)
  }

  @Test
  fun throwsIllegalArgumentExceptionWhenArrayLengthsMismatch() {
    assertThrows(IllegalArgumentException::class.java) {
      DailyForecastBuilder.build(
        dates = listOf("2026-12-17", "2026-12-18"),
        maxTemperatures = listOf(18.5),
        minTemperatures = listOf(9.2, 11.4),
        weatherCodes = listOf(0, 61),
      )
    }
  }
}
