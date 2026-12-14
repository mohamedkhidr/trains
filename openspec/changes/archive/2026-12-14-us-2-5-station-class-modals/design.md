# Design

## Context

`US-2.1` established `Station`, `BundledSqliteStationRepository`, `RoomSearchPreferencesStore`, `SearchViewModel` (Orbit MVI), `SearchScreen`, and `AppRoute.Timetable`. Currently `SearchScreen` renders a basic unsearchable `ModalBottomSheet` for stations and does not yet expose the `الدرجة / Class` selector row or multi-select modal.

See `proposal.md` for motivation and scope boundaries.

### Stitch Design References
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Search Card Trigger Row:** `be5ff7a96c054b2dbfccba4f0ba9b20b` (`البحث عن القطارات - ثيم ENR المعتمد`) — elevated row `الدرجة / Class` beneath `محطة الوصول` showing active summary (`جميع الدرجات`) + emerald star accent.
- **Station Selector Modal:** `f9c1df420a7a4e3097c6292612e0dd11` (`البحث واختيار المحطة - ENR`) — header with close (`X`) button, dynamic title (`محطة القيام` / `محطة الوصول`), matching count (`N محطة`), search input (`ابحث عن اسم المحطة...`) with emerald magnifying glass and coral clear button, clean station-name-only list inside a subtle divided dark surface card, and empty-search state (`لم يتم العثور على محطات مطابقة`).
- **Train Class Selector Modal:** `244f493655f8469684ccf9b564c92230` (`اختيار درجات وفئات القطارات - ENR`) — header with close (`X`) button, centered title (`فئات ودرجات القطارات`), `إلغاء التحديد` / `تحديد الكل` toggle action; master `الكل (جميع الفئات)` checkbox card; divider `الأسطول والدرجات المتاحة` + `N محدد` badge; multi-select checkbox rows for all 10 `tut.db` classes; sticky bottom emerald `تطبيق` button with checkmark icon.
- **Tokens:** Strictly use `NileRailTokens` (`#0E141D`, `#161C25`, `#1A2029`, `#1F2937`, `#10B981`, `#064E3B`, `#4EDEA3`, `#EF4444`, `8.dp` radius) with zero hardcoded hex values outside `NileRailTheme.kt` and zero platform (`رصيف`) references.

## Goals / Non-Goals

**Goals:**
- Reuse `BundledSQLiteDriver` to load all 10 `classes` rows from `tut.db` cleanly offline via `TrainClassRepository`.
- Provide a reusable `ArabicNormalizer` in `shared/` that matches `tut.db`'s `stations.ar_normalized` rules so both `US-2.5` (station modal search) and later features (`US-2.3` voice match, `US-5.2` offline AI) share identical Arabic normalization.
- Keep class modal edits in draft state (`draftClassIds`) until the traveler taps `تطبيق`, so dismissing/closing never mutates committed search filters.
- Carry selected class IDs into `SearchSideEffect.NavigateToTimetable` and `AppRoute.Timetable` cleanly for Epic 3 (`US-3.1`).

**Non-Goals:**
- Persisting class filters across app restarts (travelers expect default "all classes" on fresh app launch; can be revisited later without breaking the contract).
- Adding Date, Time-of-day, or Holiday filter controls (`US-2.4`).
- Adding GPS or Voice bridges (`US-2.2`, `US-2.3`).
- Executing train timetable queries (`US-3.1`).

## Decisions

### 1. Arabic Normalization Utility (`shared/src/commonMain/kotlin/com/enr/trains/data/station/ArabicNormalizer.kt`)
- Pure Kotlin function `normalizeArabic(input: String): String`:
  1. `trim().lowercase()`
  2. Replace `أ`, `إ`, `آ` → `ا`
  3. Replace `ة` → `ه`
  4. Replace `ى` → `ي`
  5. Strip Arabic diacritics/harakat (`\u064B`..`\u065F`, `\u0670`, tatweel `\u0640`)
  6. Collapse repeated whitespace to a single space
- Station filtering matches when `normalizedQuery.isEmpty()` OR `station.arNormalized.contains(normalizedQuery)` OR `normalizeArabic(station.arName).contains(normalizedQuery)` OR `station.enName.lowercase().contains(normalizedQuery)`.
- **Rationale:** Matches the exact normalization applied to `stations.ar_normalized` in `tut`, handles both Arabic and English queries, and avoids extra SQLite round-trips on every keystroke since all 656 stations are already loaded in memory (`<1ms` filter time).

### 2. Offline Train Class Catalog (`shared/src/commonMain/kotlin/com/enr/trains/data/trainclass/`)
- **Domain Model (`TrainClass`):**
  ```kotlin
  data class TrainClass(
      val id: Long,
      val arName: String,
      val enName: String,
  )
  ```
- **Repository Contract (`TrainClassRepository`):**
  ```kotlin
  interface TrainClassRepository {
      suspend fun getAllClasses(): List<TrainClass>
  }
  ```
- **SQLite Implementation (`BundledSqliteTrainClassRepository`):**
  - Constructor mirrors `BundledSqliteStationRepository`: primary constructor accepts `openConnection: suspend () -> SQLiteConnection` (for pure-Kotlin fake `SQLiteConnection` tests in `commonTest`), secondary constructor accepts `CatalogFileProvider`.
  - Query:
    ```sql
    SELECT id, ar_classname, en_classname
    FROM classes
    ORDER BY id ASC
    ```
  - Always closes `SQLiteStatement` and `SQLiteConnection` in `try / finally`.

### 3. Extended Orbit MVI Contract (`shared/src/commonMain/kotlin/com/enr/trains/feature/search/`)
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
      val selectedClassIds: Set<Long> = emptySet(), // empty = all classes included
      val isClassModalOpen: Boolean = false,
      val draftSelectedClassIds: Set<Long> = emptySet(),
      val swapCount: Int = 0,
      val validationError: SearchValidationError? = null,
      val loadErrorMessage: String? = null,
  ) {
      val filteredStations: List<Station>
          get() {
              val query = normalizeArabic(stationSearchQuery)
              if (query.isEmpty()) return stations
              return stations.filter { station ->
                  station.arNormalized.contains(query) ||
                      normalizeArabic(station.arName).contains(query) ||
                      station.enName.lowercase().contains(query)
              }
          }
  }
  ```
- **Representation of `selectedClassIds`:**
  - `selectedClassIds.isEmpty()` OR `selectedClassIds.size == trainClasses.size` represents **"جميع الدرجات" (All Classes)** — when committed, if the traveler selects every available class, normalize `selectedClassIds` to `emptySet()` so downstream Timetable queries know no `classid` restriction is needed!
  - Inside the open modal (`draftSelectedClassIds`):
    - When `openClassModal()` is called: initialize `draftSelectedClassIds = if (state.selectedClassIds.isEmpty()) state.trainClasses.map { it.id }.toSet() else state.selectedClassIds` (so all checkboxes start checked when "All Classes" is active, matching Stitch `244f4936...`!).
    - `toggleClassSelection(classId: Long)`: toggles `classId` in `draftSelectedClassIds`.
    - `toggleAllClasses()`: if `draftSelectedClassIds.size == trainClasses.size`, clears to `emptySet()` (`إلغاء التحديد`); otherwise selects all `trainClasses.map { it.id }.toSet()` (`تحديد الكل`).
    - `applyClassSelection()`: if `draftSelectedClassIds.isEmpty()`, does nothing (UI disables `تطبيق` with inline Arabic hint); otherwise commits `selectedClassIds = if (draftSelectedClassIds.size == trainClasses.size) emptySet() else draftSelectedClassIds` and closes the modal (`isClassModalOpen = false`).
    - `dismissClassModal()`: sets `isClassModalOpen = false` without modifying `selectedClassIds`.
- **Station Search Intents on `SearchViewModel`:**
  - `openStationPicker(slot: StationSlot)`: sets `activePickerSlot = slot`, `stationSearchQuery = ""`, `validationError = null`.
  - `dismissStationPicker()`: sets `activePickerSlot = null`, `stationSearchQuery = ""`.
  - `updateStationQuery(query: String)`: sets `stationSearchQuery = query`.
  - `clearStationQuery()`: sets `stationSearchQuery = ""`.
  - `selectStation(station: Station)`: updates departure/arrival, clears `activePickerSlot = null` and `stationSearchQuery = ""`, persists selection.
- **Extended `SearchSideEffect.NavigateToTimetable`:**
  ```kotlin
  sealed interface SearchSideEffect {
      data class NavigateToTimetable(
          val departureStationId: Long,
          val departureStationName: String,
          val arrivalStationId: Long,
          val arrivalStationName: String,
          val selectedClassIds: List<Long> = emptyList(),
      ) : SearchSideEffect
  }
  ```
  *(Pass `state.selectedClassIds.sorted()` on `submitSearch()`.)*

### 4. Koin Wiring (`shared/src/commonMain/kotlin/com/enr/trains/di/KoinModules.kt`)
- Register `single<TrainClassRepository> { BundledSqliteTrainClassRepository(catalogFileProvider = get()) }`.
- Pass `trainClassRepository = get()` to `SearchViewModel` (keeping a default or explicit parameter; `SearchViewModel` loads `stationRepository.getDisplayableStations()` and `trainClassRepository.getAllClasses()` on `ioDispatcher` during `loadStations()`).
- No new `expect`/`actual` bridges needed on Android or iOS.

### 5. Compose Navigation & Modals (`composeApp/src/commonMain/kotlin/com/enr/trains/`)
- **`AppRoute.Timetable`**: Add `val selectedClassIdsCsv: String = ""` (primitive `String` avoids needing a custom `NavType` in `navigation-compose`, guaranteeing crash-free Android + iOS serialization while `SearchSideEffect.NavigateToTimetable` keeps strongly typed `List<Long>`).
- **`StationSelectorModal.kt`**: Full-viewport in-window dark RTL overlay inside `SearchScreen`'s root `Box` (avoiding separate Android `DialogWindow` IME focus loss) with synchronous local `BasicTextField` state, `imePadding()`, and `PlatformBackHandler` matching Stitch `f9c1df420a7a4e3097c6292612e0dd11`.
- **`TrainClassSelectorModal.kt`**: Full-viewport in-window dark RTL overlay inside `SearchScreen`'s root `Box` with `PlatformBackHandler` matching Stitch `244f493655f8469684ccf9b564c92230` with sticky header (`X` | `فئات ودرجات القطارات` | `إلغاء التحديد` / `تحديد الكل`), scrollable `LazyColumn` (master `الكل (جميع الفئات)` + `الأسطول والدرجات المتاحة` divider + `N محدد` badge + 10 class checkbox rows), and sticky bottom `تطبيق` CTA bar.
- **`SearchScreen.kt`**: Adds the elevated `الدرجة / Class` row directly below the Arrival station field (matching Stitch `be5ff7a9...`) displaying the active class summary and triggering `onClassSelectorClick`.

## Risks / Trade-offs

- **Navigation Compose `List<Long>` route parameter runtime crash** → Mitigated by storing `selectedClassIdsCsv: String = ""` on `AppRoute.Timetable` while keeping strongly typed `List<Long>` on `SearchSideEffect.NavigateToTimetable`.
- **Android IME `inactive InputConnection` on separate `Dialog` windows & async MVI text updates** → Mitigated by rendering `StationSelectorModal` and `TrainClassSelectorModal` as full-viewport in-window overlays inside `SearchScreen`'s root `Box` with `PlatformBackHandler`, setting `android:windowSoftInputMode="adjustResize"`, and holding synchronous local Compose `mutableStateOf` text state in `StationSelectorModal` synced into `SearchViewModel.updateStationQuery`.
- **Loading `classes` alongside `stations` in `loadStations()`** → Both queries run locally on `Dispatchers.IO` in <10ms total; if `trainClassRepository.getAllClasses()` fails, handle cleanly so the error/retry path covers catalog load failures consistently.
