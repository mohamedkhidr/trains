# Design

## Context

`US-2.1` through `US-2.5` completed the Search screen and already forward `departureStationId`, `departureStationName`, `arrivalStationId`, `arrivalStationName`, `selectedClassIdsCsv`, `travelDateIso`, `timeOfDayFilterName`, `customStartMinute`, `customEndMinute`, and `holidayAndFridayOnly` through `AppRoute.Timetable` into `TimetablePlaceholderScreen`.

Inspecting `tut.db` verified:
- `travelsdata` (`14,451` rows) stores ordered stop rows with `id`, `travelid`, `stationid`, `note`, `profile`, `schedule` (`0..1439`). Route direction MUST enforce `td1.id < td2.id`.
- `93.2%` of `travelsdata` rows (`profile IN (3, 8)`) store exact minutes-from-midnight in `schedule`; the remaining `6.8%` (`profile NOT IN (3, 8)`) often include `"يصل HH:MM ص/م"` in `td.note`.
- `travels.profiles` stores comma-separated fare profile IDs (e.g., `"5,6"`, `"10"`, `"12"`, `"22,23"`). `sure_price(fromid, toid, profileid, price)` holds `609` verified fares; fallback calculation uses `sections(sectionid, stationid, dist)` distance `km = abs(d1 - d2)`, cumulative piecewise tiers in `profiles_coeffs(profileid, intervaldistance, a, b)` ordered by `id ASC` (`price = a + b * km`), and `profiles(id, profilename, rounding)`.

See `proposal.md` for motivation and scope boundaries.

### Stitch Design Reference
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Stitch Screen:** `8c80fe39141042f592177d1784a32855` (`مواعيد قطارات كفر بولين - تمييز القطارات غير المتاحة اليوم`)
- **Adapted strictly to Nile Rail Executive Tokens (`NileRailTokens`):**
  - **Sticky Route Header Bar:** Back button (`←`), centered dark route pill (`محطة القيام` ↔ circular emerald swap button ↔ `محطة الوصول`), and a compact sub-row displaying the formatted travel date, active time/class filter summary, and total train count (`<N> قطار`).
  - **Compact Train Card (`SurfaceCard`, `8.dp` corner radius, `1.dp` `SurfaceElevated` border, collapsed by default, NO chevron):**
    - Single horizontal row split cleanly into:
      1. **Schedule Box (`Modifier.weight(1f)`, `SurfaceContainer`, `8.dp` radius):** Departure time (`09:00 ص`), center timeline column (duration pill `2 س 30 د`, start-to-end horizontal connector line with dots, and stop count caption `مباشر` / `1 محطة` / `5 محطات`), and Arrival time (`11:30 ص`).
      2. **Identity & Fare Column (`widthIn(min = 84.dp)`):** Top line `905 | 115 ج.م` (single fare label, NO duplicate price!), bottom class pill (`خدمه خاصه` / `تالجو` / `مكيف روسي` / `روسي` / `محسن`).
  - **Expanded Card Details (animated with `AnimatedVisibility`, toggled on card tap):**
    - Full train route direction row: `"خط السير والوجهة: <fullOriginName> ← <fullDestinationName>"`.
    - Non-urgent train notes (`info` / stop notes, hidden in compact view; e.g. `"طريق منوف"`, `"فرنساوي"`, `"مباشر"`).
    - Cabin fare breakdown pills when the train offers multiple fare profiles (e.g. `ثانية مكيفة خاص: 115 ج.م`, `أولى مكيفة خاص: 145 ج.م`).
    - Compact action button `"عرض خط السير"` navigating to `AppRoute.TrainDetail` (ready for `US-4.1`).

## Goals / Non-Goals

**Goals:**
- Deliver an instant offline timetable query (`<30ms` on `tut.db`) enforcing `td1.id < td2.id`, respecting Search filters, and calculating accurate EGP fares with `sure_price` priority and `profiles_coeffs` fallback.
- Strictly enforce card cleanliness: zero `رصيف` platform strings, zero duplicate price labels in compact view, zero expand chevron icons, and non-urgent notes hidden until expanded.
- Keep `TimetableState` and `TimetableTrainItem` cleanly extensible for `US-3.2` (live alerts), `US-3.3` (unavailable dimming), and `US-3.4` (quick filter chips).

**Non-Goals:**
- Pulsing `<1h` green border, red Friday/holiday border, or dimmed unavailable train styling (intentionally scoped to `US-3.2` and `US-3.3` so each story stays focused and reviewable).
- Quick filter chips bar (`الكل`, `الأسرع`, `الأفخم`, `الدرجة`) (scoped to `US-3.4`).

## Decisions

### 1. Timetable Domain Models & Pure Calculators (`shared/src/commonMain/kotlin/com/enr/trains/data/timetable/`)
- **`TimetableModels.kt`:**
  - `TimetableQuery(departureStationId, arrivalStationId, selectedClassIds, travelDateIso, timeOfDayFilter, customStartMinute, customEndMinute, holidayAndFridayOnly)`
  - `CabinFare(profileId: Long, profileArName: String, priceEgp: Int, isVerified: Boolean)`
  - `TimetableTrainItem`: `trainId`, `trainNumber`, `classId`, `classArName`, `departureMinute`, `arrivalMinute`, `durationMinutes`, `intermediateStopCount`, `fullOriginStationName`, `fullDestinationStationName`, `fullDepartureMinute`, `fullArrivalMinute`, `totalStopCount`, `primaryFareEgp: Int?`, `cabinFares: List<CabinFare>`, `nonUrgentNotes: List<String>`, `rawInfo: String`, `runsOnFridays`, `runsOnHolidays`, `onlyFridaysHolidays`.
- **`ScheduleTimeResolver.kt`:**
  - `resolveStopMinute(profile: Int, schedule: Int, note: String): Int`:
    - If `profile == 3 || profile == 8`, returns `schedule.coerceIn(0, 1439)`.
    - Otherwise attempts to parse Arabic arrival time from `note` (`يصل HH:MM ص` / `يصل HH:MM م`); falls back to `schedule.coerceIn(0, 1439)` if absent.
  - `calculateDurationMinutes(departureMinute: Int, arrivalMinute: Int): Int`:
    - Handles overnight crossing cleanly: `val raw = arrivalMinute - departureMinute; if (raw < 0) raw + 1440 else raw`.
  - `formatArabicDuration(durationMinutes: Int): String` (`"8 د"`, `"2 س"`, `"2 س 30 د"`) and `formatArabicStopCount(intermediateStops: Int): String` (`"مباشر"` for `0`, `"محطة واحدة"` for `1`, `"محطتان"` for `2`, `"$n محطات"` for `3..10`, `"$n محطة"` for `11+`).
- **`FareCalculator.kt`:**
  - Pure Kotlin helper taking `profileIds: List<Long>`, `surePricesByProfile: Map<Long, Double>`, `distanceKm: Double?`, `profilesMeta: Map<Long, FareProfileMeta>`, and `coeffsByProfile: Map<Long, List<FareCoeffTier>>`:
    - For each `profileId`: uses `surePricesByProfile[profileId]` first (`isVerified = true`); otherwise walks cumulative `intervaldistance` tiers in `coeffsByProfile[profileId]` ordered by `id ASC`, computes `a + b * distanceKm`, and rounds to nearest multiple of `rounding` (`>= rounding`).
    - Returns `List<CabinFare>` sorted ascending by `priceEgp`; `primaryFareEgp = cabinFares.minOfOrNull { it.priceEgp }`.

### 2. Bundled SQLite Timetable Repository (`BundledSqliteTimetableRepository.kt`)
- Constructor accepts `openConnection: suspend () -> SQLiteConnection` (secondary constructor wraps `CatalogFileProvider`) for pure-Kotlin fake-connection testing in `commonTest`.
- Queries in a single connection lifecycle:
  1. **Directional Trains Query (enforcing `td1.id < td2.id`):**
     ```sql
     SELECT
         t.id, t.travelname, t.classid, c.ar_classname, t.profiles, t.sectionid,
         t.info, t.runs_on_fridays, t.runs_on_holidays, t.only_fridays_holidays,
         td1.id, td1.profile, td1.schedule, td1.note,
         td2.id, td2.profile, td2.schedule, td2.note,
         (SELECT COUNT(*) FROM travelsdata td_mid WHERE td_mid.travelid = t.id AND td_mid.id > td1.id AND td_mid.id < td2.id) AS inter_stops,
         s_origin.ar_stationname, s_dest.ar_stationname,
         td_first.schedule, td_last.schedule, agg.total_stops
     FROM travels t
     JOIN classes c ON c.id = t.classid
     JOIN travelsdata td1 ON td1.travelid = t.id AND td1.stationid = ?
     JOIN travelsdata td2 ON td2.travelid = t.id AND td2.stationid = ?
     JOIN (
         SELECT travelid, MIN(id) AS first_id, MAX(id) AS last_id, COUNT(id) AS total_stops
         FROM travelsdata GROUP BY travelid
     ) agg ON agg.travelid = t.id
     JOIN travelsdata td_first ON td_first.id = agg.first_id
     JOIN stations s_origin ON s_origin.id = td_first.stationid
     JOIN travelsdata td_last ON td_last.id = agg.last_id
     JOIN stations s_dest ON s_dest.id = td_last.stationid
     WHERE td1.id < td2.id
     ```
  2. **Verified Fares Query:** `SELECT profileid, price FROM sure_price WHERE (fromid = ? AND toid = ?) OR (fromid = ? AND toid = ?)`.
  3. **Distance & Fallback Coefficients Queries:** `sections` distance for `(departureStationId, arrivalStationId)` keyed by `sectionid`, plus `profiles` (`id, profilename, rounding`) and `profiles_coeffs` (`profileid, intervaldistance, a, b ORDER BY id ASC`).
- Applies `selectedClassIds`, `matchesTimeWindow(...)`, and `matchesHolidayCheckboxFilter(...)` (reusing `SearchScheduleFilters.kt`!) and sorts results chronologically by `departureMinute ASC, trainNumber ASC`.
- Registered in `sharedModule` (`KoinModules.kt`) as `single<TimetableRepository> { BundledSqliteTimetableRepository(get()) }`.

### 3. Orbit MVI Contract & ViewModel (`shared/src/commonMain/kotlin/com/enr/trains/feature/timetable/`)
- **`TimetableContract.kt`:**
  - `TimetableState`: `departureStationId`, `departureStationName`, `arrivalStationId`, `arrivalStationName`, `selectedClassIds`, `travelDateIso`, `timeOfDayFilter`, `customStartMinute`, `customEndMinute`, `holidayAndFridayOnly`, `isLoading`, `trains: List<TimetableTrainItem>`, `expandedTrainIds: Set<Long>`, `errorMessage: String?`.
  - `TimetableSideEffect`: `NavigateBack`, `NavigateToTrainDetail(...)`.
- **`TimetableViewModel.kt`:**
  - Registered in `sharedModule` via Koin `viewModel { TimetableViewModel(timetableRepository = get(), ioDispatcher = Dispatchers.IO) }`.
  - Intents:
    - `loadTimetable(query: TimetableQuery)` (idempotent guard + force reload option)
    - `toggleCardExpanded(trainId: Long)` (adds/removes `trainId` in `expandedTrainIds`)
    - `reverseRoute()` (swaps departure/arrival IDs & names, clears `expandedTrainIds`, reloads offline timetable immediately)
    - `retry()` (re-runs current query)
    - `openTrainDetail(item: TimetableTrainItem)` (posts `NavigateToTrainDetail`)
    - `navigateBack()` (posts `NavigateBack`)

### 4. Compose Multiplatform UI (`composeApp/`)
- Replace `TimetablePlaceholderScreen.kt` with `TimetableScreen.kt` and wire in `App.kt` under `composable<AppRoute.Timetable>` using `koinViewModel<TimetableViewModel>()` + `LaunchedEffect(route)` calling `viewModel.loadTimetable(...)`.
- Collect `TimetableSideEffect` for `NavigateBack` (`navController.popBackStack()`) and `NavigateToTrainDetail` (`navController.navigate(AppRoute.TrainDetail(...))`).
- Use `NileRailTokens` exclusively (`#0E141D`, `#161C25`, `#1A2029`, `#1F2937`, `#10B981`, `#064E3B`, `#4EDEA3`, `#EF4444`, `8.dp` radius); strictly zero hardcoded `0xFF` colors, zero `رصيف` strings, zero duplicate price labels, and zero expand chevron icons.

## Risks / Trade-offs

- **Non-3/8 `travelsdata.profile` rows without arrival note (`<5%` of stops)** → Mitigated by `ScheduleTimeResolver` parsing Arabic `يصل HH:MM ص/م` notes when present and falling back gracefully to `schedule` with overnight wrap-around so durations are always non-negative and readable.
- **Pairs missing from `sure_price` (minor local stations)** → Mitigated by `FareCalculator`'s piecewise `profiles_coeffs` + `sections.dist` + `profiles.rounding` calculation, falling back to `null` (`"--"`) only if neither `sure_price` nor shared `sectionid` distance exists.
- **Large train lists on busy corridors (e.g. Cairo–Tanta with 60+ trains)** → Rendered with `LazyColumn` and stable `key = { it.trainId }` for smooth 60fps scrolling on Android & iOS.
