# PLAN.md — Local Weather Forecast (MVP Build Plan)

## Phase 1: Project Setup

- [ ] **Create the Android project:** Use Kotlin and Jetpack Compose in Android Studio.
- [ ] **Add core dependencies:** Add Retrofit, a JSON converter (Kotlinx Serialization or Moshi), Coroutines, Lifecycle `ViewModel`, and Room for local caching.
- [ ] **Add internet permission:** Include `android.permission.INTERNET` in `AndroidManifest.xml`.
- [ ] **Set up the folder structure:** Create separate packages for `data`, `domain`, and `ui` so code stays organised from day one.

## Phase 2: Data Layer (Network & Cache)

- [ ] **Define DTOs (Data Transfer Objects):** Create Kotlin data classes that match the JSON structure from Open-Meteo (forecast and geocoding endpoints).
- [ ] **Create Retrofit API interfaces:**
  - [ ] One endpoint to search cities by name (`geocoding-api.open-meteo.com`).
  - [ ] One endpoint to fetch current weather and the multi-day forecast (`api.open-meteo.com`).
- [ ] **Add a weather code mapper:** Write one lookup helper that converts Open-Meteo WMO codes into a readable text label and an icon.
- [ ] **Set up Room (basic cache):** Store the last selected city and its most recent forecast JSON or mapped rows so the app opens with data offline.
- [ ] **Build the `WeatherRepository`:** Combine Retrofit and Room here. Fetch fresh data on `Dispatchers.IO`, save it to Room, and return a clean result object (`Success` or `Error`).

## Phase 3: State Management (`ViewModel`)

- [ ] **Define UI state:** Create a single immutable state class covering:
  - `Loading` (spinner or skeleton)
  - `Success` (current temperature, condition, city name, time zone, daily forecast list, last updated timestamp)
  - `Error` (clear message plus a retry button)
- [ ] **Build `WeatherViewModel`:**
  - [ ] Expose state using a read-only `StateFlow`.
  - [ ] Load the cached city on app start.
  - [ ] Add a `searchCity(query: String)` function with a short debounce delay before calling the API.
  - [ ] Add a `refresh()` function to re-fetch current data safely.

## Phase 4: User Interface (Jetpack Compose)

- [ ] **City Search Bar:** Let the user type a city name, pick from matching results, and save their choice.
- [ ] **Current Weather Section:** Show the city name, current temperature, weather label/icon, and the last updated time.
- [ ] **Multi-Day Forecast List:** Display a clean `LazyColumn` showing the next 7 days with day name, icon, high temperature, and low temperature.
- [ ] **Loading & Error Views:** Show a loading indicator during fetches and a simple message with a **Retry** button if the request fails.

## Phase 5: Basic Testing & Checks

- [ ] **Test offline behaviour:** Turn on aeroplane mode and confirm the app shows the cached forecast with a timestamp instead of crashing.
- [ ] **Test bad input:** Search for a city that does not exist and verify it shows an empty-state message.
- [ ] **Test unit formatting:** Check that temperatures and dates match the selected city's time zone.
- [ ] **Test error recovery:** Trigger a failed request and confirm tapping **Retry** reloads the data.
