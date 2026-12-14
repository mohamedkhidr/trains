# Tasks

## 1. Offline Timetable Data Layer, Time Resolver & Fare Calculator (`shared/`)

- [x] 1.1 Create `TimetableModels.kt`, `ScheduleTimeResolver.kt` (`resolveStopMinute`, `calculateDurationMinutes` with overnight wrap-around, `formatArabicDuration`, `formatArabicStopCount`, non-urgent note extraction), and `FareCalculator.kt` (`sure_price` lookup first, piecewise `profiles_coeffs` + `sections.dist` + `profiles.rounding` fallback), and verify all edge cases in `ScheduleTimeResolverTest` and `FareCalculatorTest` via `./gradlew :shared:testDebugUnitTest`.
- [x] 1.2 Create `BundledSqliteTimetableRepository.kt` (`TimetableRepository` querying `tut` enforcing `td1.id < td2.id`, joining `travels`, `travelsdata`, `classes`, `stations`, `sure_price`, `sections`, `profiles`, `profiles_coeffs`, applying class/time-of-day/holiday filters and sorting by departure time), register in `KoinModules.kt`, and verify SQL clauses, filter logic, and resource closing in `TimetableRepositoryTest` via `./gradlew :shared:testDebugUnitTest`.

## 2. Timetable Orbit MVI Contract, ViewModel & Tests (`shared/`)

- [x] 2.1 Create `TimetableContract.kt` (`TimetableState`, `TimetableSideEffect`, `TimetableCopy`) and `TimetableViewModel.kt` (`loadTimetable`, `toggleCardExpanded`, `reverseRoute`, `retry`, `openTrainDetail`, `navigateBack`), and register `TimetableViewModel` in `KoinModules.kt`.
- [x] 2.2 Write `TimetableViewModelTest` (`orbit-test`) covering initial offline load, empty state, error & retry recovery, expanding/collapsing train cards independently, reversing route direction, and `NavigateToTrainDetail` / `NavigateBack` side effects; update `KoinModulesTest` to resolve `TimetableViewModel` and verify via `./gradlew :shared:testDebugUnitTest`.

## 3. Compact Expandable Train Cards UI & Navigation Wiring (`composeApp/`)

- [x] 3.1 Create `TimetableScreen.kt` (replacing `TimetablePlaceholderScreen.kt`) with the dark RTL Nile Rail Executive route header (back button, departure ↔ arrival swap, date/filter/count summary), `LazyColumn` of compact collapsed-by-default train cards (train number, class badge, single `ج.م` fare, departure/arrival times, duration pill, stop count — strictly zero `رصيف` labels, zero duplicate prices, zero expand chevrons), tap-to-expand inline panel (full route direction, non-urgent notes, cabin fare breakdown, `"عرض خط السير"` action), and loading/empty/error states using `NileRailTokens` exclusively.
- [x] 3.2 Wire `TimetableScreen` and `koinViewModel<TimetableViewModel>()` in `App.kt` under `composable<AppRoute.Timetable>` (forwarding `NavigateToTrainDetail` and `NavigateBack`), remove obsolete `TimetablePlaceholderScreen.kt`, and verify clean build via `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-3-1-compact-expandable-train-cards --strict`) and confirm zero hardcoded `0xFF` colors or `رصيف` strings in `TimetableScreen.kt`.

## Workflow follow-up

- Review implementation against GitHub Issue `#7` (`US-3.1`) acceptance criteria.
- Run `/openspec-archive-change us-3-1-compact-expandable-train-cards`, commit and push with `Closes #7`.
