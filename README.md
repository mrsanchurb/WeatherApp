# Local Weather Forecast (Android)

An offline-first Android weather app built with **Kotlin** and **Jetpack Compose**. It fetches current conditions and a 7-day forecast from [Open-Meteo](https://open-meteo.com/) using **Retrofit**, caches the latest result locally in **Room**, and displays it in a clean Material 3 interface.

> **No API key required:** Open-Meteo's free weather and geocoding endpoints work out of the box without sign-up or keys.

## Features (MVP)

- **City Search:** Search for any city by name with debounced geocoding requests.
- **Current Weather:** View the current temperature, weather condition label/icon, and local time zone.
- **7-Day Forecast:** Browse daily high and low temperatures with mapped WMO weather icons.
- **Offline Cache:** Saves the last selected city and its latest forecast in Room so the app opens with data and a `last updated` timestamp when offline.
- **Clear States:** Explicit `Loading`, `Success`, and `Error` views with a working **Retry** button.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3)
- **Architecture:** MVVM (`UI` -> `ViewModel` -> `Repository` -> `Retrofit` / `Room`)
- **Networking:** Retrofit + JSON converter (Kotlinx Serialization or Moshi)
- **Async & State:** Kotlin Coroutines + `StateFlow`
- **Local Database:** Room (SQLite)

## Project Structure

```text
/
├── AGENTS.md                  # Instructions and guardrails for AI coding agents
├── README.md                  # Project overview and setup guide
├── .agents/
│   ├── rules/
│   │   └── android-compose.md # Scoped Compose and architecture rules
│   └── skills/
│       └── retrofit-room-sync/
│           └── SKILL.md
└── docs/
    ├── SPEC.md                # MVP scope and acceptance rules
    ├── PLAN.md                # Phase-by-phase build order
    ├── API_CONTRACT.md        # Open-Meteo endpoints and WMO code mappings
    └── TASKS.md               # Progress checklist
```

## Future Features (Roadmap)

Planned enhancements to add after the MVP is complete:

- **Hourly Forecast:** Add a horizontal scrolling row showing temperature and conditions hour by hour.
- **Unit Toggle:** Let users switch between Celsius (`°C`) and Fahrenheit (`°F`), plus wind speed units (`km/h`, `mph`, `m/s`).
- **Saved Cities:** Save multiple favourite locations and swipe between them.
- **Device Location (GPS):** Auto-detect the user's current city using Android location services (with proper runtime permission handling).
- **Pull-to-Refresh:** Swipe down on the main screen to trigger an immediate forecast update.
- **Detailed Metrics:** Display humidity, wind speed, UV index, feels-like temperature, sunrise/sunset times, and chance of rain.
- **Home Screen Widget:** Add a compact Android widget (Glance) showing the current temperature and icon.
- **Weather Alerts & Notifications:** Notify users of severe weather changes or daily morning summaries.
- **Dynamic Themes:** Adjust accent colours or icons subtly based on current weather and day/night time.
