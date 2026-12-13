# Design

## Context

`US-1.1` established the dual-database foundation (`BundledSQLiteDriver` reading bundled `tut.db` + Room KMP `EnrUserDatabase` in `enr_user.db`), Koin DI (`sharedModule` + `platformModule`), Orbit MVI (`SplashViewModel`), and Compose Navigation (`AppRoute.Splash` → `AppRoute.Search` rendering `SearchPlaceholderScreen`).

See `proposal.md` for motivation and scope boundaries.

### Stitch Design Reference
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Stitch Screen:** `be5ff7a96c054b2dbfccba4f0ba9b20b` (`البحث عن القطارات - ثيم ENR المعتمد`)
- **Visual mapping to Nile Rail Executive tokens (`NileRailTokens`):**
  - Canvas background: `BackgroundPrimary` (`#0E141D`)
  - Search card container: `SurfaceCard` (`#161C25`) with `1.dp` border (`SurfaceElevated`) and `CornerRadius` (`8.dp`)
  - Station input cards: `SurfaceContainer` (`#1A2029`) / `SurfaceElevated` (`#1F2937`) with `CornerRadius` (`8.dp`)
  - Origin badge accent: `AccentEmerald` (`#10B981`) on `AccentEmeraldMuted` (`#064E3B`)
  - Destination badge accent: `ErrorCoral` (`#EF4444`) on subtle coral tint
  - Center floating swap button: circular `AccentEmerald` (`#10B981`) button overlapping the seam between Departure and Arrival cards with `180°` animated rotation per tap
  - Primary CTA (`بحث`): full-width `AccentEmerald` (`#10B981`) button with dark `BackgroundPrimary` text and `CornerRadius` (`8.dp`)
  - Note: Controls belonging to later stories (Voice/Train-number top bar from `US-2.3`, GPS chip from `US-2.2`, Class/Date/Time/Holiday filters from `US-2.4`/`US-2.5`, Bottom Navigation Bar) are intentionally omitted in `US-2.1` while keeping the card layout cleanly extensible for those stories.

## Goals / Non-Goals

**Goals:**
- Provide a clean, testable offline `StationRepository` in `shared/` querying `tut.db` (`stations` where `disp = 1`) so Epic 2 (`US-2.1`–`US-2.5`) and Epic 3 can reuse the same station model and repository.
- Establish `SearchViewModel` (Orbit MVI) with immutable `SearchState`, explicit intents, and one-shot `SearchSideEffect` navigation.
- Persist the traveler's last selected departure/arrival station IDs using existing Room `AppPreferenceDao` (`EnrUserDatabase`) without requiring a Room schema bump.
- Wire type-safe `AppRoute.Timetable` in Compose Navigation with a Nile Rail Executive placeholder screen ready to be replaced in `US-3.1`.

**Non-Goals:**
- Implementing live search input or class multi-select modals (deferred to `US-2.5`).
- Adding GPS or Voice Speech-to-Text `expect`/`actual` bridges (deferred to `US-2.2` and `US-2.3`).
- Running `travelsdata` route queries or fare calculations (deferred to `US-3.1`).
- Modifying `EnrUserDatabase` schema version `1`.

## Decisions

### 1. Offline Station Catalog Access (`shared/src/commonMain/kotlin/com/enr/trains/data/station/`)
- **Domain Model (`Station`):**
  ```kotlin
  data class Station(
      val id: Long,
      val arName: String,
      val arNormalized: String,
      val enName: String,
      val lat: Double,
      val lng: Double,
  )
  ```
- **Repository Contract (`StationRepository`):**
  ```kotlin
  interface StationRepository {
      suspend fun getDisplayableStations(): List<Station>
      suspend fun getStationById(id: Long): Station?
  }
  ```
- **SQLite Implementation (`BundledSqliteStationRepository`):**
  - Resolves the catalog path via `CatalogFileProvider.ensureCatalogDatabaseFile().path` (no-op copy once already copied during Splash) and opens read-only queries via `BundledSQLiteDriver().open(dbPath)` with explicit `try / finally` closing for statements and connections (consistent with `BundledSqliteQueryRunner`).
  - Query:
    ```sql
    SELECT id, ar_stationname, ar_normalized, en_stationname, lat, lng
    FROM stations
    WHERE disp = 1
    ORDER BY ar_stationname ASC
    ```
  - Single-station query (`getStationById`):
    ```sql
    SELECT id, ar_stationname, ar_normalized, en_stationname, lat, lng
    FROM stations
    WHERE id = ? AND disp = 1
    LIMIT 1
    ```
  - **Rationale:** Matches the established dual-DB architecture (`BundledSQLiteDriver` for read-only `tut.db`), automatically excludes the 22 hidden/internal stations (`disp = 0`), and provides `arNormalized`, `lat`, and `lng` already ready for `US-2.2` (GPS nearest station) and `US-2.5` (Arabic normalized search).
  - **Alternative considered:** Creating Room `@Entity` mappings against `tut.db`. Rejected because `tut` carries a legacy 37-table `room_master_table` identity hash and `US-1.1` already locked `BundledSQLiteDriver` for read-only `tut.db`.

### 2. Persisting Last-Selected Stations via Room `AppPreferenceDao`
- Reuse `EnrUserDatabase.preferenceDao()` with preference keys:
  - `"search_departure_station_id"`
  - `"search_arrival_station_id"`
- Wrap preference access behind a tiny interface (`SearchPreferencesStore`) implemented by `RoomSearchPreferencesStore(preferenceDao: AppPreferenceDao)` so `SearchViewModel` unit tests run cleanly in `commonTest` with an in-memory fake and zero Android/iOS runtime dependency.
- **Default Stations:** When no saved preferences exist (or saved IDs are no longer in the catalog), default to:
  - Departure: Cairo (`DEFAULT_DEPARTURE_STATION_ID = 19100L`, fallback to first station if absent in a test fixture)
  - Arrival: Alexandria (`DEFAULT_ARRIVAL_STATION_ID = 21100L`, fallback to second station if absent in a test fixture)
- **Rationale:** Zero Room schema migration (stays at version `1`), instant offline UX with meaningful Egyptian railway defaults, and restores the traveler's recent route across app restarts.

### 3. Orbit MVI Contract (`shared/src/commonMain/kotlin/com/enr/trains/feature/search/`)
- **State (`SearchState`):**
  ```kotlin
  enum class StationSlot { DEPARTURE, ARRIVAL }

  enum class SearchValidationError {
      MISSING_STATIONS,
      SAME_STATION,
  }

  data class SearchState(
      val isLoadingStations: Boolean = true,
      val stations: List<Station> = emptyList(),
      val departureStation: Station? = null,
      val arrivalStation: Station? = null,
      val activePickerSlot: StationSlot? = null,
      val swapCount: Int = 0,
      val validationError: SearchValidationError? = null,
      val loadErrorMessage: String? = null,
  )
  ```
- **Intents (methods on `SearchViewModel : ViewModel(), ContainerHost<SearchState, SearchSideEffect>`):**
  - `loadStations()` — invoked on init (via `onCreate` in Orbit `container`) and on retry; loads `StationRepository.getDisplayableStations()`, resolves saved IDs from `SearchPreferencesStore` or defaults (Cairo/Alexandria), updates state on `ioDispatcher`.
  - `openStationPicker(slot: StationSlot)` — sets `activePickerSlot = slot` and clears `validationError`.
  - `dismissStationPicker()` — sets `activePickerSlot = null`.
  - `selectStation(station: Station)` — assigns `station` to `activePickerSlot`, clears `activePickerSlot` and `validationError`, and persists updated IDs via `SearchPreferencesStore`.
  - `swapStations()` — swaps `departureStation` and `arrivalStation`, increments `swapCount` (drives `180f * swapCount` smooth animation in Compose), clears `validationError`, and persists swapped IDs.
  - `submitSearch()` — validates:
    - If `departureStation == null || arrivalStation == null` → sets `validationError = SearchValidationError.MISSING_STATIONS`.
    - Else if `departureStation.id == arrivalStation.id` → sets `validationError = SearchValidationError.SAME_STATION`.
    - Else clears `validationError` and emits `SearchSideEffect.NavigateToTimetable(departureStation, arrivalStation)`.
- **Side Effects (`SearchSideEffect`):**
  ```kotlin
  sealed interface SearchSideEffect {
      data class NavigateToTimetable(
          val departureStationId: Long,
          val departureStationName: String,
          val arrivalStationId: Long,
          val arrivalStationName: String,
      ) : SearchSideEffect
  }
  ```

### 4. Koin Dependency Injection (`shared/src/commonMain/kotlin/com/enr/trains/di/KoinModules.kt`)
- Add to `sharedModule`:
  - `single<StationRepository> { BundledSqliteStationRepository(catalogFileProvider = get()) }`
  - `single<SearchPreferencesStore> { RoomSearchPreferencesStore(preferenceDao = get<EnrUserDatabase>().preferenceDao()) }`
  - `viewModel { SearchViewModel(stationRepository = get(), preferencesStore = get(), ioDispatcher = Dispatchers.IO) }`
- No changes needed to `platformModule()` on Android or iOS — `CatalogFileProvider` and `EnrUserDatabase` are already provided per platform.

### 5. Navigation & Compose UI (`composeApp/src/commonMain/kotlin/com/enr/trains/`)
- **`AppRoute.kt`**: Add:
  ```kotlin
  @Serializable
  data class Timetable(
      val departureStationId: Long,
      val departureStationName: String,
      val arrivalStationId: Long,
      val arrivalStationName: String,
  ) : AppRoute
  ```
- **`SearchScreen.kt`**:
  - Root `Surface` with `MaterialTheme.colorScheme.background` (`#0E141D`) and `safeDrawingPadding()`.
  - Centered `Column(verticalArrangement = Arrangement.Center)` hosting the Nile Rail Executive search card (`SurfaceCard`, `8.dp` radius, `1.dp` `SurfaceElevated` border).
  - Card header: emerald pulsing/active dot + `"تحديد محطتي السفر"` + active departure pill (`"محطة ${departureStation.arName}"`).
  - Stacked Departure (`محطة القيام`) and Arrival (`محطة الوصول`) station cards inside a `Box` with the floating circular emerald swap button (`تبديل المحطتين`) centered on the horizontal midline between them (`Alignment.Center`), rotating `180f * state.swapCount` via `animateFloatAsState`.
  - Inline `#EF4444` validation error text rendered inside the card above the search button when `validationError != null`.
  - Full-width emerald primary search button (`بحث`) with `8.dp` corner radius.
  - When `state.activePickerSlot != null`, opens a Material 3 `ModalBottomSheet` (dark `SurfaceCard` background) titled `"محطة القيام"` or `"محطة الوصول"` showing a `LazyColumn` of station names from `state.stations` (tapping a row calls `onSelectStation`). This lightweight sheet makes `US-2.1` fully functional while keeping the full searchable modal + class multi-select modal cleanly scoped to `US-2.5`.
- **`TimetablePlaceholderScreen.kt`**:
  - Minimal Nile Rail Executive dark RTL screen displaying the chosen route (`fromStationName → toStationName`) and a back button (`رجوع`) calling `navController.popBackStack()`. Replaced by real timetable cards in `US-3.1`.
- **Platform Bridges:** None required for `US-2.1` (GPS and Voice bridges are introduced in `US-2.2` and `US-2.3`).

## Risks / Trade-offs

- **Loading all 656 stations into `SearchState.stations` on entry** → Reading 656 small rows from local SQLite takes <10ms on `Dispatchers.IO`, keeping the picker responsive with zero network latency; `US-2.5` can later switch to query-on-type against `ar_normalized` if desired while reusing `StationRepository`.
- **Lightweight picker sheet in `US-2.1` vs full searchable modal in `US-2.5`** → Providing a minimal selectable list sheet now ensures `US-2.1` genuinely satisfies *"select a departure and arrival station"* without duplicating `US-2.5`'s search bar and class selector work; `US-2.5` replaces only the modal composable while keeping `openStationPicker` / `selectStation` intact.
- **No Material Icons Extended dependency currently in `composeApp/build.gradle.kts`** → Either use vector drawables / lightweight Compose `Canvas` / core `material-icons` or add standard Compose Material icons cleanly without bloating iOS/Android bundles; prefer crisp custom vector `ImageVector` or simple `Icons` available in Compose Multiplatform.
