# Proposal

Refs #7 — `[US-3.1] Compact Expandable Train Cards`

## Why

Epic 2 (`Train Search & Filtering`) is complete, but tapping `"بحث"` on the Search screen still lands on `TimetablePlaceholderScreen`. Travelers need a fast, dense, scannable offline timetable backed by the bundled `tut` SQLite catalog where each train card displays essential departure, arrival, duration, stop count, class, and ticket fare (`ج.م`) in a compact default view and expands on tap to reveal full route direction and non-urgent notes.

## What Changes

- **Offline Timetable & Fare Calculation Layer (`shared/`):**
  - Add `TimetableRepository` (`BundledSqliteTimetableRepository`) querying `tut` (`travels`, `travelsdata`, `classes`, `stations`, `sure_price`, `sections`, `profiles`, `profiles_coeffs`) enforcing `td1.id < td2.id` for route direction and applying the search criteria passed from `SearchScreen` (class filter, time-of-day window, Friday/holiday filter).
  - Add pure-Kotlin `FareCalculator` (verified `sure_price` lookup first, symmetric pair fallback, then piecewise `profiles_coeffs` + `sections.dist` + `profiles.rounding`) and `TimetableTimeFormatter` (handling `travelsdata.profile` timestamp notes, overnight wrap-around duration, and compact Arabic duration/stop labels).
- **Timetable Orbit MVI Feature (`shared/`):**
  - Add `TimetableContract` (`TimetableState`, `TimetableTrainItem`, `TimetableSideEffect`) and `TimetableViewModel` (`ContainerHost<TimetableState, TimetableSideEffect>`) managing offline loading, card expand/collapse toggling, one-tap route reversal, error retry, and navigation to `AppRoute.TrainDetail`.
- **Compact Expandable Timetable UI (`composeApp/`):**
  - Replace `TimetablePlaceholderScreen` with `TimetableScreen` following the Nile Rail Executive theme (`#0E141D` / `#161C25` / `#10B981`, `8.dp` radius, RTL Arabic) and Stitch screen `8c80fe39141042f592177d1784a32855`.
  - Render compact collapsed-by-default train cards (train number, class pill, single ticket price in `ج.م`, departure/arrival times, duration, stop count — strictly zero platform `رصيف` labels, zero duplicate price labels, zero expand chevrons) that expand smoothly on tap to show full train origin-to-destination direction, non-urgent notes, multi-cabin fare breakdown, and a route-details action.

## Capabilities

### New Capabilities
- `train-timetable`: Offline station-to-station railway timetable queried from the bundled catalog with fare calculation, route header reversal, and compact expandable train cards.

### Modified Capabilities
<!-- None — Search navigation contract (`AppRoute.Timetable`) already forwards all required parameters. -->

## Scope & Impact

- **In Scope:**
  - `shared/`: `TimetableModels.kt`, `FareCalculator.kt`, `ScheduleTimeResolver.kt`, `BundledSqliteTimetableRepository.kt`, `TimetableContract.kt`, `TimetableViewModel.kt`, Koin DI registration, and unit + `orbit-test` suites in `commonTest`.
  - `composeApp/`: `TimetableScreen.kt` (replacing `TimetablePlaceholderScreen.kt`), compact expandable `TrainScheduleCard`, route header bar, empty/error states, and `App.kt` Koin ViewModel wiring for Android & iOS.
- **Out of Scope (deferred to follow-up Epic 3 & Epic 4 issues):**
  - Color-coded live alerts (green `<1h` pulsing border + `"ينطلق بعد..."`, red Friday/holiday border) — deferred to `US-3.2` (Issue `#8`).
  - Dimmed unavailable trains visibility and unavailable badges on non-operating days — deferred to `US-3.3` (Issue `#9`).
  - Quick timetable filter chips (`الكل`, `الأسرع`, `الأفخم`, `الدرجة`) — deferred to `US-3.4` (Issue `#10`).
  - Full stop-by-stop route timeline (`US-4.1`, Issue `#11`) and coach specs modal (`US-4.2`, Issue `#12`).
