package com.example.weatherapp.domain

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherFormattersTest {
  @Test
  fun formatsTemperaturesWithRoundingAndNoNegativeZero() {
    assertEquals("21°C", TemperatureFormatter.formatCelsius(21.4))
    assertEquals("22°C", TemperatureFormatter.formatCelsius(21.6))
    assertEquals("0°C", TemperatureFormatter.formatCelsius(-0.2))
    assertEquals("-5°C", TemperatureFormatter.formatCelsius(-4.8))
    assertEquals("24° / 15°", TemperatureFormatter.formatHighLow(23.6, 15.2))
  }

  @Test
  fun formatsWindSpeedInKmh() {
    assertEquals("14 km/h", WindSpeedFormatter.formatKmh(13.7))
  }

  @Test
  fun formatsDatesAndLastUpdatedAccordingToCityTimezone() {
    // 2026-12-18T02:30:00Z ->
    // In America/Los_Angeles (UTC-8): 2026-12-17 18:30 (Thu)
    // In Asia/Tokyo (UTC+9):          2026-12-18 11:30 (Fri)
    val utcParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    val instantMillis = utcParser.parse("2026-12-18T02:30:00Z")!!.time

    assertEquals(
      "Today",
      WeatherDateFormatter.formatDayLabel(
        isoDate = "2026-12-17",
        timezoneId = "America/Los_Angeles",
        nowMillis = instantMillis,
        locale = Locale.US,
      ),
    )
    assertEquals(
      "Fri",
      WeatherDateFormatter.formatDayLabel(
        isoDate = "2026-12-18",
        timezoneId = "America/Los_Angeles",
        nowMillis = instantMillis,
        locale = Locale.US,
      ),
    )
    assertEquals(
      "Today",
      WeatherDateFormatter.formatDayLabel(
        isoDate = "2026-12-18",
        timezoneId = "Asia/Tokyo",
        nowMillis = instantMillis,
        locale = Locale.US,
      ),
    )
    assertEquals(
      "Dec 17, 18:30",
      WeatherDateFormatter.formatLastUpdated(
        epochMillis = instantMillis,
        timezoneId = "America/Los_Angeles",
        locale = Locale.US,
      ),
    )
    assertEquals(
      "Dec 18, 11:30",
      WeatherDateFormatter.formatLastUpdated(
        epochMillis = instantMillis,
        timezoneId = "Asia/Tokyo",
        locale = Locale.US,
      ),
    )
  }
}
