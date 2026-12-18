# TASKS.md — MVP Execution Checklist

Update checkboxes as each slice passes build and review.

## Phase 1: Project Setup

- [x] Create Kotlin + Jetpack Compose Android project in Android Studio.
- [x] Add Retrofit, JSON converter, Coroutines, Lifecycle `ViewModel`, and Room dependencies.
- [x] Add `INTERNET` permission in `AndroidManifest.xml` (after approval).
- [x] Create `data/remote`, `data/local`, `data/repository`, `domain`, and `ui` packages.

## Phase 2: Data Layer

- [x] Create Geocoding and Forecast DTOs matching `docs/API_CONTRACT.md`.
- [x] Create Retrofit interfaces for `geocoding-api.open-meteo.com` and `api.open-meteo.com`.
- [x] Implement `WeatherCodeMapper` and unit/temperature formatters in `domain/`.
- [x] Create Room entity, DAO, and database for last selected city + cached forecast.
- [x] Implement `WeatherRepository` with `Dispatchers.IO`, cache-first load, and `Result` wrapper.

## Phase 3: State Management

- [x] Define immutable `WeatherUiState` (`Loading`, `Success`, `Error`).
- [x] Implement `WeatherViewModel` with `StateFlow`, startup cache load, debounced `searchCity`, and `refresh`.

## Phase 4: User Interface

- [x] Build debounced city search UI with result selection and persistence.
- [x] Build current weather card (city, temperature, icon, label, time zone, `last updated`).
- [x] Build 7-day `LazyColumn` forecast list (day, icon, high, low).
- [x] Build loading and error states with a working **Retry** button.

## Phase 5: Verification

- [x] Offline test: aeroplane mode shows cached data and timestamp without crashing.
- [x] Bad input test: unknown city shows an empty-state message.
- [x] Formatting test: temperatures and dates align with the city `timezone`.
- [x] Error recovery test: failed fetch recovers on **Retry**.
- [x] `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` pass.
