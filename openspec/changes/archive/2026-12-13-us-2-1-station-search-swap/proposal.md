# Proposal

> **GitHub Issue:** Refs #2 / Closes #2 (`[US-2.1] Station-to-Station Search & Swap`)

## Why

After the splash screen finishes initializing the offline `tut` railway catalog (`US-1.1`), travelers currently land on a static placeholder screen (`SearchPlaceholderScreen`) with no way to choose stations or initiate a train search. Travelers need a fast, vertically centered station-to-station search experience with one-tap station swapping so they can immediately pick departure and arrival cities and proceed to the train timetable offline.

## What Changes

- Replace `SearchPlaceholderScreen` with the primary Nile Rail Executive **Search Screen** matching Stitch screen `be5ff7a96c054b2dbfccba4f0ba9b20b` (`البحث عن القطارات - ثيم ENR المعتمد`) for station-to-station selection and swap.
- Add offline station catalog access in `shared/` (`Station` model + `StationRepository` reading displayable `stations` where `disp = 1` from bundled `tut.db` via `BundledSQLiteDriver`) and persist the traveler's last selected departure/arrival station IDs in `EnrUserDatabase` (`AppPreferenceDao`), defaulting to Cairo (`19100`) and Alexandria (`21100`) on first launch.
- Add `SearchViewModel` (Orbit MVI `ContainerHost<SearchState, SearchSideEffect>`) managing departure/arrival station selection, one-tap station swap, same-station/missing-station validation, and navigation to the Timetable route.
- Add a lightweight station selection sheet triggered by tapping the departure (`محطة القيام`) or arrival (`محطة الوصول`) field so travelers can choose any displayable station from `tut.db` immediately (to be upgraded with full search filtering and class multi-select modals in `US-2.5`).
- Add a type-safe `AppRoute.Timetable` navigation destination with a clean Nile Rail Executive placeholder screen displaying the selected departure and arrival stations and back navigation (to be replaced by the full timetable in `US-3.1`–`US-3.4`).

### Scope Breakdown

- **In Scope (`shared/`):**
  - `Station` domain model, `StationRepository` interface, and `BundledSqliteStationRepository` querying `tut.db` (`WHERE disp = 1`).
  - `SearchState`, `SearchSideEffect`, `StationSlot`, and `SearchViewModel` (Orbit MVI) registered in `sharedModule` (Koin).
  - Persistence of last selected departure/arrival station IDs in `EnrUserDatabase` (`AppPreferenceDao`).
  - Unit tests in `shared/src/commonTest` (`orbit-test` for `SearchViewModel` and SQLite/fake tests for station repository behavior).
- **In Scope (`composeApp/commonMain` — Android & iOS shared UI):**
  - Vertically centered Nile Rail Executive dark RTL `SearchScreen` card with departure (`محطة القيام`) and arrival (`محطة الوصول`) fields, floating circular one-tap swap button (`تبديل المحطتين`), inline validation feedback, and full-width emerald primary search CTA (`بحث`).
  - Lightweight station picker sheet reading stations from `SearchState` so both station fields are genuinely selectable.
  - `AppRoute.Timetable` destination and `TimetablePlaceholderScreen` wired in `App.kt`.
- **In Scope (Android & iOS platform wiring):**
  - Shared `NavHost` and Koin `koinViewModel<SearchViewModel>()` work automatically across Android (`MainActivity`) and iOS (`MainViewController`) without new platform-specific bridges.
- **Out of Scope (deferred to subsequent issues):**
  - Nearest Station GPS button & location bridge (`US-2.2` / `#3`).
  - Train-number search mode toggle & Voice Speech-to-Text (`US-2.3` / `#4`).
  - Date picker, time-of-day pills, and holiday/Friday checkbox filters (`US-2.4` / `#5`).
  - Dedicated searchable station modal with live `ar_normalized` filtering and multi-select train class modal (`US-2.5` / `#6`).
  - Actual timetable train queries, expandable cards, alerts, and schedule filters (`US-3.1`–`US-3.4` / `#7`–`#10`).
  - Bottom navigation bar tabs for Home, Stations, Delays, and Favorites.

## Capabilities

### New Capabilities
- `train-search`: Offline station-to-station departure and arrival selection backed by the bundled railway catalog, one-tap station swap, route validation, and navigation to the Timetable destination.

### Modified Capabilities
<!-- None: splash-screen requirements remain unchanged; only its target placeholder screen is replaced by the real Search screen. -->

## Impact

- **`shared/`**: Adds `com.enr.trains.data.station` (`Station`, `StationRepository`, `BundledSqliteStationRepository`) and `com.enr.trains.feature.search` (`SearchContract`, `SearchViewModel`), updates `KoinModules.kt`, and adds `commonTest` unit tests.
- **`composeApp/`**: Replaces `SearchPlaceholderScreen.kt` with `SearchScreen.kt` (and lightweight station selection sheet), adds `TimetablePlaceholderScreen.kt`, and extends `AppRoute.kt` and `App.kt` with `AppRoute.Timetable`.
- **Dependencies & Platforms**: Zero new Gradle dependencies and zero new `expect`/`actual` platform bridges required; Android and iOS share 100% of the UI and MVI logic.
