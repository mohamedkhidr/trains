# Tasks

## 1. Offline Station Catalog & Preferences Data Layer (`shared/`)

- [x] 1.1 Create `Station` domain model, `StationRepository`, and `BundledSqliteStationRepository` in `shared/src/commonMain/kotlin/com/enr/trains/data/station/` querying `stations WHERE disp = 1` via `BundledSQLiteDriver`, and add unit tests verifying displayable filtering (`disp = 1`), Arabic sorting, and `getStationById` lookup (`./gradlew :shared:testDebugUnitTest`).
- [x] 1.2 Create `SearchPreferencesStore` and `RoomSearchPreferencesStore` backed by `EnrUserDatabase.preferenceDao()` for persisting `"search_departure_station_id"` and `"search_arrival_station_id"`, and verify round-trip persistence behavior in `shared/src/commonTest` (`./gradlew :shared:testDebugUnitTest`).

## 2. Search Orbit MVI ViewModel & Koin Wiring (`shared/`)

- [x] 2.1 Implement `SearchContract` (`StationSlot`, `SearchValidationError`, `SearchState`, `SearchSideEffect`) and `SearchViewModel` (`ContainerHost<SearchState, SearchSideEffect>`) handling offline station loading, Cairo/Alexandria defaults, saved-selection restoration, picker open/select/dismiss, one-tap swap with persistence, validation (missing/same station), and `NavigateToTimetable` emission.
- [x] 2.2 Write `SearchViewModelTest` in `shared/src/commonTest` using `orbit-test` covering default Cairo→Alexandria load, saved station restore, catalog load failure & retry, station selection persistence, one-tap swap (both filled and single-filled), same-station/missing-station validation errors, and valid `NavigateToTimetable` emission; verify tests pass via `./gradlew :shared:testDebugUnitTest`.
- [x] 2.3 Register `StationRepository`, `SearchPreferencesStore`, and `SearchViewModel` in `sharedModule` (`KoinModules.kt`) and extend `KoinModulesTest` to verify `SearchViewModel` resolves cleanly from Koin (`./gradlew :shared:testDebugUnitTest`).

## 3. Nile Rail Executive Search UI & Timetable Navigation (`composeApp/`)

- [x] 3.1 Extend `AppRoute.kt` with `@Serializable data class Timetable(departureStationId, departureStationName, arrivalStationId, arrivalStationName)` and create `TimetablePlaceholderScreen.kt` displaying the chosen route and a back button in Nile Rail Executive dark RTL styling; verify compilation with `./gradlew :composeApp:compileDebugKotlinAndroid`.
- [x] 3.2 Implement `SearchScreen.kt` (replacing `SearchPlaceholderScreen.kt`) matching Stitch screen `be5ff7a96c054b2dbfccba4f0ba9b20b` using `NileRailTokens` only: vertically centered `#161C25` search card on `#0E141D`, header `تحديد محطتي السفر` with active departure pill, `محطة القيام` and `محطة الوصول` cards, floating circular emerald swap button (`تبديل المحطتين`) with 180° animated rotation, inline `#EF4444` validation & load-error/retry states, full-width emerald `بحث` button, and lightweight station selection bottom sheet; verify no platform (`رصيف`) text or hardcoded hex colors exist outside `NileRailTokens`.
- [x] 3.3 Wire `SearchViewModel`, `SearchScreen`, `SearchSideEffect.NavigateToTimetable`, and `AppRoute.Timetable` in `App.kt` so both Android (`MainActivity`) and iOS (`MainViewController`) share the complete Search → Timetable navigation flow; verify with `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-2-1-station-search-swap --strict`) and confirm zero test failures, clean debug APK build, and strict OpenSpec validation pass.

## Workflow follow-up

- Review the completed implementation against GitHub Issue `#2` (`US-2.1`) acceptance criteria.
- Run `/openspec-archive-change us-2-1-station-search-swap` once verified, then commit and push with `Closes #2`.
