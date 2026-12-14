# Proposal

> **GitHub Issue:** Refs #6 / Closes #6 (`[US-2.5] Station & Class Selector Modals`)

## Why

The Search screen (`US-2.1`) currently uses a basic unsearchable bottom sheet for all 656 railway stations and has no way for travelers to filter by train class (`الدرجة / Class`). Scrolling through 656 stations without Arabic-normalized search is slow, and travelers need an uncluttered multi-select train class modal to narrow results before viewing the timetable.

## What Changes

- Upgrade the temporary station picker into the full Stitch-aligned **Searchable Station Selector Modal** (`f9c1df420a7a4e3097c6292612e0dd11`): dynamic title (`محطة القيام` / `محطة الوصول`), live search input with Arabic normalization (`stations.ar_normalized` + English fallback), clear query button, clean station-name-only list, and Arabic empty-search state.
- Add offline train class catalog access in `shared/` (`TrainClass` model + `TrainClassRepository` / `BundledSqliteTrainClassRepository` querying `classes` from `tut.db` via `BundledSQLiteDriver`).
- Add the `الدرجة / Class` trigger row inside the `SearchScreen` card displaying the active class summary (`جميع الدرجات`, single class name, or selected count) and opening the Stitch-aligned **Multi-Select Train Class Modal** (`244f493655f8469684ccf9b564c92230`): centered title (`فئات ودرجات القطارات`), `إلغاء التحديد` / `تحديد الكل` toggle action, `الكل (جميع الفئات)` master row, multi-select checkboxes for all 10 `tut.db` classes, selected count badge, and sticky `تطبيق` button.
- Extend `SearchViewModel`, `SearchSideEffect.NavigateToTimetable`, and `AppRoute.Timetable` to carry the selected train class IDs (empty = all classes) into the Timetable destination.

### Scope Breakdown

- **In Scope (`shared/`):**
  - `ArabicNormalizer` utility (`أ/إ/آ → ا`, `ة → ه`, `ى → ي`, strip harakat `[\u064B-\u065F]`) matching `tut.db`'s `stations.ar_normalized` convention.
  - `TrainClass` domain model, `TrainClassRepository`, and `BundledSqliteTrainClassRepository` querying `classes` from `tut.db`.
  - Extended `SearchState`, `SearchSideEffect.NavigateToTimetable(selectedClassIds)`, and `SearchViewModel` intents for live station search filtering (`updateStationQuery`, `clearStationQuery`) and draft-committed class multi-selection (`openClassModal`, `dismissClassModal`, `toggleClassSelection`, `toggleAllClasses`, `applyClassSelection`).
  - Koin registration of `TrainClassRepository` in `sharedModule` and unit tests (`ArabicNormalizerTest`, `BundledSqliteTrainClassRepositoryTest`, updated `SearchViewModelTest` with `orbit-test`, updated `KoinModulesTest`).
- **In Scope (`composeApp/commonMain` — Android & iOS shared UI):**
  - Dedicated `StationSelectorModal` composable replacing the temporary `US-2.1` bottom sheet, matching Stitch `f9c1df420a7a4e3097c6292612e0dd11`.
  - `الدرجة / Class` row inside `SearchScreen` card + dedicated `TrainClassSelectorModal` composable matching Stitch `244f493655f8469684ccf9b564c92230`.
  - Updated `AppRoute.Timetable` and `TimetablePlaceholderScreen` displaying the active class filter summary alongside departure and arrival stations.
- **In Scope (Android & iOS platform wiring):**
  - Shared Compose Multiplatform UI and Koin DI cover both Android and iOS without new `expect`/`actual` bridges.
- **Out of Scope (deferred to subsequent issues):**
  - Date picker, time-of-day pills (`الكل` / `صباحاً` / `مساءً` / `محدد`), and holiday checkbox (`US-2.4` / `#5`).
  - Nearest Station GPS button & location bridge (`US-2.2` / `#3`).
  - Train-number search toggle & Voice Speech-to-Text (`US-2.3` / `#4`).
  - Actual timetable SQL filtering by `classid` (`US-3.1` / `#7`).

## Capabilities

### New Capabilities
<!-- None: extends the existing `train-search` capability. -->

### Modified Capabilities
- `train-search`: Adds searchable Arabic-normalized single-station selector modal requirements, multi-select train class modal requirements backed by `tut.db` `classes`, and updates timetable navigation to forward selected class filters.

## Impact

- **`shared/`**: Adds `ArabicNormalizer.kt`, `com.enr.trains.data.trainclass` (`TrainClass`, `TrainClassRepository`), extends `SearchContract.kt`, `SearchViewModel.kt`, `KoinModules.kt`, and `commonTest` unit tests.
- **`composeApp/`**: Adds `StationSelectorModal.kt` and `TrainClassSelectorModal.kt`, updates `SearchScreen.kt`, `AppRoute.kt`, `TimetablePlaceholderScreen.kt`, and `App.kt`.
- **Dependencies & Platforms**: Zero new Gradle dependencies and zero new platform bridges; works identically on Android and iOS offline.
