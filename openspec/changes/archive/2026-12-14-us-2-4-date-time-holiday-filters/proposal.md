# Proposal

> **GitHub Issue:** Refs #5 / Closes #5 (`[US-2.4] Date, Time & Holiday Filters`)

## Why

With station selection (`US-2.1`) and searchable station/class modals (`US-2.5`) in place, travelers still cannot filter their search by travel date, time of day, or Friday/holiday operating schedules—causing them to see trains outside their travel window or trains that do not operate on holidays. Adding date, time-of-day pills, and the Friday/holiday checkbox completes the core filter controls on the Search card so travelers only see relevant departures when moving to the timetable.

## What Changes

- Add a **`تاريخ الرحلة` (Travel Date)** selector row to `SearchScreen` matching Stitch screen `be5ff7a96c054b2dbfccba4f0ba9b20b`, defaulting to today from the local device clock (`kotlinx-datetime`) and opening a dark RTL Arabic date-picker overlay with quick day presets (`اليوم`, `غداً`, `بعد غد`) and a monthly calendar grid highlighting Fridays and disabling past dates.
- Add the 4-pill **Time-of-Day radio selector** (`الكل` / `صباحاً` / `مساءً` / `محدد`) directly below the date row, revealing a clean inline custom time-window control (`من` / `إلى`) when `محدد` is chosen.
- Add the **`قطارات الجمع والإجازات`** toggle checkbox pill above the primary `بحث` button so travelers can filter specifically for Friday/holiday-operating trains.
- Add pure-Kotlin search filter evaluation helpers in `shared/` (`TimeOfDayFilter`, `SearchDateProvider`, `matchesTimeWindow`, `matchesHolidayFilter`) ready for Epic 3 timetable queries, and extend `SearchState`, `SearchViewModel`, `SearchSideEffect.NavigateToTimetable`, and `AppRoute.Timetable` to carry all selected date/time/holiday filters into the Timetable screen.

### Scope Breakdown

- **In Scope (`shared/`):**
  - `TimeOfDayFilter` (`ALL`, `MORNING`, `EVENING`, `CUSTOM`), `SearchDateProvider` (backed by `Clock.System.todayIn(TimeZone.currentSystemDefault())`), Arabic date/time formatting helpers, and reusable schedule-filter predicates (`matchesTimeWindow`, `matchesOperatingDayFilter`).
  - Extended `SearchState`, `SearchSideEffect.NavigateToTimetable`, and `SearchViewModel` intents (`openDatePicker`, `dismissDatePicker`, `selectTravelDate`, `selectTimeOfDay`, `updateCustomTimeRange`, `toggleHolidayAndFridayOnly`), including validation when custom end time precedes start time.
  - Koin registration for `SearchDateProvider` and comprehensive unit tests (`SearchDateFilterTest`, extended `SearchViewModelTest` with `orbit-test`, updated `KoinModulesTest`).
- **In Scope (`composeApp/commonMain` — Android & iOS shared UI):**
  - `تاريخ الرحلة` row, 4-column time-of-day radio pill row (`الكل` / `صباحاً` / `مساءً` / `محدد`), inline custom time range stepper (`من` / `إلى`), and `قطارات الجمع والإجازات` checkbox pill inside `SearchScreen.kt` matching Stitch `be5ff7a96c054b2dbfccba4f0ba9b20b`.
  - In-window dark RTL `TravelDatePickerModal.kt` with quick shortcuts (`اليوم`, `غداً`, `بعد غد`), Arabic month/weekday headers, Friday highlights, disabled past dates, and `PlatformBackHandler`.
  - Updated `AppRoute.Timetable`, `TimetablePlaceholderScreen`, and `App.kt` forwarding and displaying the selected date, time-of-day window, and Friday/holiday filter state.
- **In Scope (Android & iOS platform wiring):**
  - Shared `kotlinx-datetime` and Compose Multiplatform UI work identically on Android and iOS offline with zero new platform bridges.
- **Out of Scope (deferred to subsequent issues):**
  - Nearest Station GPS button & location bridge (`US-2.2` / `#3`).
  - Train-number search toggle & Voice Speech-to-Text (`US-2.3` / `#4`).
  - Executing timetable SQL queries and rendering dimmed unavailable train cards (`US-3.1`–`US-3.4` / `#7`–`#10`).

## Capabilities

### New Capabilities
<!-- None: extends the existing `train-search` capability. -->

### Modified Capabilities
- `train-search`: Adds travel date selection (defaulting to today offline), time-of-day radio pill filtering (`الكل` / `صباحاً` / `مساءً` / `محدد` with custom window), Friday/holiday checkbox filtering (`قطارات الجمع والإجازات`), and updates timetable navigation to forward all date, time, and holiday filters.

## Impact

- **`shared/`**: Adds `SearchScheduleFilters.kt` (`TimeOfDayFilter`, `SearchDateProvider`, Arabic formatters, filter predicates), extends `SearchContract.kt`, `SearchViewModel.kt`, `KoinModules.kt`, and `commonTest` unit tests.
- **`composeApp/`**: Adds `TravelDatePickerModal.kt`, updates `SearchScreen.kt`, `AppRoute.kt`, `TimetablePlaceholderScreen.kt`, and `App.kt`.
- **Dependencies & Platforms**: Zero new Gradle dependencies (`kotlinx-datetime` is already configured in `shared/` and `composeApp/`) and zero new `expect`/`actual` bridges.
