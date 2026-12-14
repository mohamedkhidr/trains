# Design

## Context

`US-2.1` and `US-2.5` established `SearchViewModel`, `SearchScreen`, `StationSelectorModal`, `TrainClassSelectorModal`, and `AppRoute.Timetable`. `SearchScreen` currently shows departure/arrival stations, 1-tap swap, and the `الدرجة / Class` row, and now needs the remaining filter controls shown on the approved Stitch Search screen.

See `proposal.md` for motivation and scope boundaries.

### Stitch Design Reference
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Stitch Screen:** `be5ff7a96c054b2dbfccba4f0ba9b20b` (`البحث عن القطارات - ثيم ENR المعتمد`)
- **Card order inside `SearchScreen` (top to bottom):**
  1. Card header (`تحديد محطتي السفر` + active departure badge)
  2. Departure (`محطة القيام`) & Arrival (`محطة الوصول`) fields + floating center Swap button (`تبديل المحطتين`)
  3. `الدرجة / Class` trigger row (`US-2.5`)
  4. **`تاريخ الرحلة` trigger row** (`اليوم • ...` + calendar icon in emerald) — opens dark RTL in-window `TravelDatePickerModal`
  5. **4-column Time-of-Day radio pill grid** (`الكل` / `صباحاً` / `مساءً` / `محدد`) — active pill uses `AccentEmeraldMuted` tint + `AccentEmerald` border + `PrimaryGlow` bold text; inactive pills use `SurfaceContainer` + `SurfaceElevated` border
  6. **Inline Custom Time Range row** (visible only when `محدد` is selected): `من` and `إلى` hour steppers (`00:00`–`23:00` / `23:59`) inside `SurfaceContainer` with `8.dp` radius
  7. **`قطارات الجمع والإجازات` checkbox pill** (`SurfaceContainer`, emerald border when checked, calendar-check accent + checkbox)
  8. Inline validation banner (when `validationError != null`)
  9. Full-width emerald primary CTA (`بحث`)
- **Tokens:** Strictly `NileRailTokens` (`#0E141D`, `#161C25`, `#1A2029`, `#1F2937`, `#10B981`, `#064E3B`, `#4EDEA3`, `#F59E0B`, `#EF4444`, `8.dp` radius), RTL Arabic default, zero hardcoded hex values outside `NileRailTheme.kt`, zero platform (`رصيف`) references.

## Goals / Non-Goals

**Goals:**
- Keep date retrieval 100% offline and unit-testable via an injected `SearchDateProvider` backed by `kotlinx-datetime` `Clock.System.todayIn(TimeZone.currentSystemDefault())`.
- Provide reusable pure-Kotlin filter predicates in `shared/` (`matchesTimeWindow`, `matchesHolidayFilter`) aligned directly with `tut.db`'s `travels` operating-day columns (`runs_on_fridays`, `runs_on_holidays`, `only_fridays_holidays`) so Epic 3 (`US-3.1`) can plug them directly into timetable queries without duplicating logic.
- Render `TravelDatePickerModal` as an in-window dark RTL overlay inside `SearchScreen`'s root `Box` with `PlatformBackHandler`, matching the proven `US-2.5` overlay pattern and ensuring consistent Arabic month/day names regardless of device OS locale.
- Forward all filters as primitive Kotlinx-Serialization fields on `AppRoute.Timetable` (no custom `NavType` required).

**Non-Goals:**
- Querying Egypt public holiday calendars from a remote API (app is 100% offline; Friday is detected automatically from `LocalDate.dayOfWeek == DayOfWeek.FRIDAY`, and the explicit `قطارات الجمع والإجازات` checkbox filters for holiday/Friday-operating trains using `tut.db` flags).
- Querying `travelsdata` or rendering train timetable cards (`US-3.1`–`US-3.4`).
- Adding GPS or Voice/Train-number controls (`US-2.2`, `US-2.3`).

## Decisions

### 1. Time-of-Day, Date Provider, & Schedule Filter Helpers (`shared/src/commonMain/kotlin/com/enr/trains/feature/search/SearchScheduleFilters.kt`)
- **Enum (`TimeOfDayFilter`):**
  ```kotlin
  enum class TimeOfDayFilter(val arLabel: String) {
      ALL("الكل"),
      MORNING("صباحاً"),
      EVENING("مساءً"),
      CUSTOM("محدد"),
  }
  ```
- **Clock abstraction (`SearchDateProvider`):**
  ```kotlin
  interface SearchDateProvider {
      fun today(): LocalDate
  }

  class SystemSearchDateProvider : SearchDateProvider {
      override fun today(): LocalDate =
          Clock.System.todayIn(TimeZone.currentSystemDefault())
  }
  ```
- **Time window semantics (minutes since midnight `0..1439`):**
  - `ALL`: `0..1439`
  - `MORNING`: `0..719` (`00:00` – `11:59`)
  - `EVENING`: `720..1439` (`12:00` – `23:59`)
  - `CUSTOM`: `customStartMinute..customEndMinute` (defaults: `360` = `06:00` to `1080` = `18:00`; valid when `customStartMinute <= customEndMinute`).
  - Pure helper `matchesTimeWindow(departureMinute: Int, filter: TimeOfDayFilter, customStartMinute: Int, customEndMinute: Int): Boolean`.
- **Operating-day / Holiday predicate (ready for `US-3.1`–`US-3.3`):**
  ```kotlin
  fun matchesHolidayCheckboxFilter(
      holidayAndFridayOnly: Boolean,
      runsOnFridays: Boolean,
      runsOnHolidays: Boolean,
      onlyFridaysHolidays: Boolean,
  ): Boolean
  ```
  - When `holidayAndFridayOnly == false`: returns `true` (all trains considered; day-of-week availability badge handled in `US-3.3`).
  - When `holidayAndFridayOnly == true`: returns `onlyFridaysHolidays || (runsOnFridays && runsOnHolidays)` — filtering out trains marked `"لا يعمل الجمع والأجازات"` (`runs_on_fridays = 0` / `runs_on_holidays = 0`, the 101 restricted services in `tut.db`) so only Friday/holiday-operating trains remain!
- **Arabic Date & Time Formatting (`formatArabicTravelDate(date: LocalDate, today: LocalDate): String` & `formatArabicMinute(minuteOfDay: Int): String`):**
  - When `date == today`: `"اليوم • ${dayOfMonth} ${arabicMonthName}"` (e.g., `"اليوم • 14 ديسمبر"`).
  - When `date == today.plus(DatePeriod(days = 1))`: `"غداً • ${dayOfMonth} ${arabicMonthName}"`.
  - Otherwise: `"${arabicWeekdayName} • ${dayOfMonth} ${arabicMonthName}"` (e.g., `"الجمعة • 18 ديسمبر"`).
  - `formatArabicMinute(360)` → `"06:00 ص"`, `formatArabicMinute(1080)` → `"06:00 م"`, `formatArabicMinute(0)` → `"12:00 ص"`, `formatArabicMinute(720)` → `"12:00 م"`.

### 2. Extended Orbit MVI Contract (`shared/src/commonMain/kotlin/com/enr/trains/feature/search/`)
- **Extended `SearchValidationError`:**
  - Add `INVALID_CUSTOM_TIME_RANGE` with `SearchCopy.ERROR_INVALID_TIME_RANGE = "وقت النهاية يجب أن يكون بعد وقت البداية."`.
- **Extended `SearchState`:**
  ```kotlin
  data class SearchState(
      val isLoadingStations: Boolean = true,
      val stations: List<Station> = emptyList(),
      val stationSearchQuery: String = "",
      val departureStation: Station? = null,
      val arrivalStation: Station? = null,
      val activePickerSlot: StationSlot? = null,
      val trainClasses: List<TrainClass> = emptyList(),
      val selectedClassIds: Set<Long> = emptySet(),
      val isClassModalOpen: Boolean = false,
      val draftSelectedClassIds: Set<Long> = emptySet(),
      val todayDate: LocalDate? = null,
      val travelDate: LocalDate? = null,
      val isDatePickerOpen: Boolean = false,
      val timeOfDayFilter: TimeOfDayFilter = TimeOfDayFilter.ALL,
      val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE, // 360 (06:00)
      val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,     // 1080 (18:00)
      val holidayAndFridayOnly: Boolean = false,
      val swapCount: Int = 0,
      val validationError: SearchValidationError? = null,
      val loadErrorMessage: String? = null,
  )
  ```
  - In `SearchViewModel` `container(initialState = SearchState(todayDate = dateProvider.today(), travelDate = dateProvider.today()), ...)` so the initial state immediately defaults to `today` synchronously with zero blank flicker!
- **New Intents on `SearchViewModel`:**
  - `openDatePicker()` → sets `isDatePickerOpen = true`, clears `validationError`.
  - `dismissDatePicker()` → sets `isDatePickerOpen = false`.
  - `selectTravelDate(date: LocalDate)` → ignores dates `< todayDate`; otherwise sets `travelDate = date`, `isDatePickerOpen = false`, clears `validationError`.
  - `selectTimeOfDay(filter: TimeOfDayFilter)` → sets `timeOfDayFilter = filter`, clears `validationError`.
  - `adjustCustomStartHour(deltaHours: Int)` / `adjustCustomEndHour(deltaHours: Int)` (or `updateCustomTimeRange(startMinute: Int, endMinute: Int)`) → clamps within `0..1380` / `0..1439` and clears `validationError`.
  - `toggleHolidayAndFridayOnly()` → toggles `holidayAndFridayOnly = !state.holidayAndFridayOnly`.
- **Updated `submitSearch()` Validation:**
  1. Missing departure/arrival → `MISSING_STATIONS`
  2. Same departure/arrival → `SAME_STATION`
  3. `timeOfDayFilter == TimeOfDayFilter.CUSTOM && customEndMinute < customStartMinute` → `INVALID_CUSTOM_TIME_RANGE`
  4. Valid → emits `SearchSideEffect.NavigateToTimetable(...)` with `travelDateIso`, `timeOfDayFilter`, `customStartMinute`, `customEndMinute`, and `holidayAndFridayOnly`.

### 3. Koin Wiring (`shared/src/commonMain/kotlin/com/enr/trains/di/KoinModules.kt`)
- Register `single<SearchDateProvider> { SystemSearchDateProvider() }`.
- Pass `dateProvider = get()` into `SearchViewModel` (defaulting to `SystemSearchDateProvider()` for convenience).
- Zero changes to Android/iOS `platformModule()`.

### 4. Navigation & Compose UI (`composeApp/src/commonMain/kotlin/com/enr/trains/`)
- **`AppRoute.Timetable`**: Extend with primitive fields (all with defaults):
  ```kotlin
  @Serializable
  data class Timetable(
      val departureStationId: Long,
      val departureStationName: String,
      val arrivalStationId: Long,
      val arrivalStationName: String,
      val selectedClassIdsCsv: String = "",
      val travelDateIso: String = "",
      val timeOfDayFilterName: String = TimeOfDayFilter.ALL.name,
      val customStartMinute: Int = DEFAULT_CUSTOM_START_MINUTE,
      val customEndMinute: Int = DEFAULT_CUSTOM_END_MINUTE,
      val holidayAndFridayOnly: Boolean = false,
  ) : AppRoute
  ```
- **`TravelDatePickerModal.kt`**: Full-viewport in-window dark RTL overlay inside `SearchScreen`'s root `Box` (`PlatformBackHandler` enabled):
  - Header: Close (`X`) + centered title `"تاريخ الرحلة"`.
  - Quick shortcut chips row: `"اليوم"`, `"غداً"`, `"بعد غد"` (emerald highlight when active).
  - Month navigator (`<` previous month disabled when on current month | `"ديسمبر 2026"` | `>` next month up to +6 months).
  - 7-column RTL calendar grid starting Saturday (`س`, `ح`, `ن`, `ث`, `ر`, `خ`, `ج`):
    - Past dates (`< today`): muted/disabled (`alpha = 0.3f`, non-clickable).
    - Fridays: subtle `WarningAmber` accent label/border so travelers spot Friday schedules immediately.
    - Selected date: filled `AccentEmerald` circle with dark `BackgroundPrimary` bold day number.
    - Tapping any valid date immediately selects it and closes the overlay.
- **`SearchScreen.kt`**: Adds `تاريخ الرحلة` row, 4-column time-of-day radio pill row, animated/conditional custom time-range stepper row (`من` / `إلى` with `-` / `+` 1-hour buttons), and `قطارات الجمع والإجازات` checkbox pill.
- **`TimetablePlaceholderScreen.kt`**: Displays active date, time-of-day label (including custom range if `محدد`), class filter count, and Friday/holiday indicator so every filter is visibly verified end-to-end on device.

## Risks / Trade-offs

- **Custom Arabic calendar overlay vs Material 3 `DatePickerDialog`** → Material 3 `DatePickerDialog` inherits device system locale (often English on Egyptian phones) and opens a separate Android `Dialog` window; a lightweight pure-Kotlin `kotlinx-datetime` in-window calendar overlay guarantees 100% Arabic RTL formatting, exact Nile Rail Executive dark styling, Friday indicators, and zero Android/iOS dialog quirks.
- **Hour-granularity steppers for `محدد` custom range** → Stepping by 1 hour (`00:00`–`23:00` / `23:59`) is fast, thumb-friendly, and works identically on Android & iOS without a heavy clock dial; `SearchState` still stores minutes (`0..1439`) so finer granularity can be added later without changing contracts.
