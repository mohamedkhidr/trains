# Tasks

## 1. Offline Device Clock & Live Alert Evaluator (`shared/`)

- [x] 1.1 Create `TimetableClockProvider.kt` (`TimetableClockProvider`, `SystemTimetableClockProvider`) and `TimetableAlertEvaluator.kt` (`TrainAlertKind`, `TrainCardAlert`, `evaluateTrainAlert`, `formatDepartingSoonBanner`) in `shared/src/commonMain/kotlin/com/enr/trains/feature/timetable/`, register `TimetableClockProvider` in `KoinModules.kt`, and verify boundary cases (`-1`, `0`, `1`, `2`, `10`, `59`, `60` minutes, future travel date, Friday/holiday restriction, combined `<1h` + holiday restriction) in `TimetableAlertEvaluatorTest` via `./gradlew :shared:testDebugUnitTest`.

## 2. Timetable Orbit MVI Live Clock Integration & Tests (`shared/`)

- [x] 2.1 Extend `TimetableContract.kt` (`nowDate`, `nowMinuteOfDay`, `alertFor(train)`) and `TimetableViewModel.kt` (inject `TimetableClockProvider`, populate clock snapshot on load/retry/reverse, add `refreshLiveAlerts()` with no-op deduplication).
- [x] 2.2 Extend `TimetableViewModelTest` (`orbit-test`) to verify live clock population on load, `refreshLiveAlerts()` updating countdowns when time advances and no-oping when unchanged, and alert evaluation on `TimetableState`; update `KoinModulesTest` if needed and verify via `./gradlew :shared:testDebugUnitTest`.

## 3. Color-Coded Alert Borders, Pulsing Dot & Expanded Status UI (`composeApp/`)

- [x] 3.1 Update `TimetableScreen.kt` to hoist a shared pulsing animation (`rememberInfiniteTransition`), render `#10B981` emerald border + pulsing green dot merged with `"مغادرة قريباً (ينطلق بعد ...)"` for `DEPARTING_SOON` trains, render `#EF4444` red border + `"لا يعمل الجمع والأجازات"` top strip for `HOLIDAY_RESTRICTION` trains, keep non-urgent route notes hidden in compact view, and display non-urgent remaining time (`>= 1h` in `WarningAmber` or `"غادر بالفعل"` in `ErrorCoral`) inside the expanded panel using `NileRailTokens` exclusively.
- [x] 3.2 Wire a 30-second periodic `LaunchedEffect` ticker calling `viewModel.refreshLiveAlerts()` under `composable<AppRoute.Timetable>` in `App.kt` and verify clean Android assembly via `./gradlew :composeApp:assembleDebug`.

## 4. End-to-End Integration Verification

- [x] 4.1 Run full verification suite (`./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug --no-daemon` and `openspec validate us-3-2-color-coded-live-alerts --strict`) and confirm zero hardcoded `0xFF` colors or `رصيف` strings in `TimetableScreen.kt`.

## Workflow follow-up

- Review implementation against GitHub Issue `#8` (`US-3.2`) acceptance criteria.
- Run `/openspec-archive-change us-3-2-color-coded-live-alerts`, commit and push with `Closes #8`.
