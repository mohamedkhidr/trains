# Design

## Context

`US-3.1` implemented `BundledSqliteTimetableRepository`, `TimetableViewModel`, and `TimetableScreen` with compact collapsed-by-default train cards (`TimetableTrainItem` already carries `departureMinute`, `runsOnFridays`, `runsOnHolidays`, `onlyFridaysHolidays`, and `nonUrgentNotes`). Inspecting `tut.db` confirmed `101` trains have `runs_on_fridays = 0` and `runs_on_holidays = 0`, `1` has `runs_eve_of_holiday = 0`, `1` has `only_fridays_holidays = 1`, and `687` run daily.

See `proposal.md` for motivation and scope boundaries.

### Stitch Design Reference
- **Stitch Project:** `projects/7959726737429175079` (`UI UX Redesign Studio`)
- **Stitch Screen:** `8c80fe39141042f592177d1784a32855` (`مواعيد قطارات كفر بولين - تمييز القطارات غير المتاحة اليوم`)
- **Alert Card Treatments (adapted to `NileRailTokens`):**
  - **Departing Soon (`< 1h` today — Stitch Card 1):**
    - `2.dp` emerald border (`NileRailTokens.AccentEmerald` `#10B981`).
    - Compact top banner (`AccentEmerald.copy(alpha = 0.12f)`, bottom border `AccentEmerald.copy(alpha = 0.30f)`) containing a dual-layer pulsing emerald dot (animated ping halo + solid core in `PrimaryGlow` / `AccentEmerald`) beside merged bold text `"مغادرة قريباً (ينطلق بعد 38 دقيقة)"` (or `"مغادرة الآن"` at `0` min).
    - Departure clock text highlighted in `WarningAmber` to draw the eye immediately.
  - **Friday / Holiday Restriction (Stitch Card 5 alert strip):**
    - `1.5.dp` red border (`NileRailTokens.ErrorCoral` `#EF4444`).
    - Compact top banner (`ErrorCoral.copy(alpha = 0.12f)`, bottom border `ErrorCoral.copy(alpha = 0.35f)`) with a crisp warning triangle icon and bold `#EF4444` text `"لا يعمل الجمع والأجازات"`.
  - **Expanded Non-Urgent Status Row (Stitch Card 2 & 3):**
    - Inside the expanded details panel only (never in compact view): shows `"ينطلق بعد 2 س 15 د"` in `WarningAmber` when `>= 60` minutes away today, or `"غادر بالفعل"` in `ErrorCoral` when already departed today, keeping non-urgent route notes (`ملاحظة خط السير: ...`) inside the expanded panel.

## Goals / Non-Goals

**Goals:**
- Compute all live departure countdowns and operating-day alert states 100% offline from the local device clock via an injectable `TimetableClockProvider` so every time boundary (`-1`, `0`, `1`, `59`, `60`, future dates) is deterministic in unit tests.
- Keep alert rendering lightweight in `LazyColumn` by sharing a single `rememberInfiniteTransition` pulse alpha/scale across visible cards rather than creating dozens of independent animations.
- Automatically refresh the live clock minute every 30 seconds while `TimetableScreen` is active so `"ينطلق بعد X دقيقة"` updates smoothly without user action.

**Non-Goals:**
- Dimming/grayscaling unavailable trains on Fridays or adding `"غير متاح اليوم"` availability badges (explicitly scoped to `US-3.3`, Issue `#9`).
- Filtering/sorting chips (`الكل`, `الأسرع`, `الأفخم`, `الدرجة`) (scoped to `US-3.4`, Issue `#10`).

## Decisions

### 1. Offline Device Clock Provider (`shared/src/commonMain/kotlin/com/enr/trains/feature/timetable/TimetableClockProvider.kt`)
- ```kotlin
  interface TimetableClockProvider {
      fun nowDate(): LocalDate
      fun nowMinuteOfDay(): Int
  }

  class SystemTimetableClockProvider : TimetableClockProvider {
      override fun nowDate(): LocalDate =
          Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

      override fun nowMinuteOfDay(): Int {
          val dt = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
          return dt.hour * 60 + dt.minute
      }
  }
  ```
- Registered in `sharedModule` (`KoinModules.kt`) as `single<TimetableClockProvider> { SystemTimetableClockProvider() }` and injected into `TimetableViewModel` (defaulting to `SystemTimetableClockProvider()` for backwards-compatible test instantiation).

### 2. Pure Live Alert Evaluator (`shared/src/commonMain/kotlin/com/enr/trains/feature/timetable/TimetableAlertEvaluator.kt`)
- **Models:**
  ```kotlin
  enum class TrainAlertKind {
      NONE,
      DEPARTING_SOON,
      HOLIDAY_RESTRICTION,
  }

  data class TrainCardAlert(
      val kind: TrainAlertKind,
      val compactBannerText: String? = null,
      val secondaryRestrictionText: String? = null,
      val expandedTimeStatusText: String? = null,
      val isDeparted: Boolean = false,
      val remainingMinutes: Int? = null,
  )
  ```
- **Evaluation Rules (`evaluateTrainAlert(train, travelDateIso, nowDate, nowMinuteOfDay)`):**
  1. Parse `travelDateIso` into `LocalDate?` (`runCatching { LocalDate.parse(travelDateIso) }.getOrNull()`). Treat `isToday = (travelDate == null || travelDate == nowDate)`.
  2. Compute `remainingMinutes = if (isToday) train.departureMinute - nowMinuteOfDay else null`.
  3. Determine `holidayRestrictionText`:
     - `!train.runsOnFridays && !train.runsOnHolidays` → `"لا يعمل الجمع والأجازات"`
     - `!train.runsOnFridays` → `"لا يعمل يوم الجمعة"`
     - `!train.runsOnHolidays` → `"لا يعمل في الأجازات"`
     - Otherwise `null`.
  4. Determine `isDepartingSoon = remainingMinutes != null && remainingMinutes in 0..59`.
  5. Classify `TrainAlertKind`:
     - If `isDepartingSoon`:
       - `kind = TrainAlertKind.DEPARTING_SOON`
       - `compactBannerText = formatDepartingSoonBanner(remainingMinutes)` (`0` → `"مغادرة الآن"`, `1` → `"مغادرة قريباً (ينطلق بعد دقيقة واحدة)"`, `2` → `"مغادرة قريباً (ينطلق بعد دقيقتين)"`, `3..10` → `"مغادرة قريباً (ينطلق بعد $m دقائق)"`, `11..59` → `"مغادرة قريباً (ينطلق بعد $m دقيقة)"`)
       - `secondaryRestrictionText = holidayRestrictionText` (shown as a subtle inline red pill inside the strip if both apply so the restriction is never hidden!).
     - Else if `holidayRestrictionText != null`:
       - `kind = TrainAlertKind.HOLIDAY_RESTRICTION`
       - `compactBannerText = holidayRestrictionText`
     - Else:
       - `kind = TrainAlertKind.NONE`
  6. Compute `expandedTimeStatusText` (shown only in expanded panel, never compact):
     - `remainingMinutes == null` (future date) → `null`
     - `remainingMinutes < 0` → `"غادر بالفعل"` (`isDeparted = true`)
     - `remainingMinutes >= 60` → `"ينطلق بعد ${formatArabicDuration(remainingMinutes)}"`
     - `remainingMinutes in 0..59` → `null` (already merged into the compact green top strip — no duplication!).

### 3. Orbit MVI Extension (`TimetableContract.kt` & `TimetableViewModel.kt`)
- Add `val nowDate: LocalDate? = null` and `val nowMinuteOfDay: Int? = null` to `TimetableState`.
- Add helper `TimetableState.alertFor(train: TimetableTrainItem): TrainCardAlert` delegating to `evaluateTrainAlert(...)`.
- `TimetableViewModel`:
  - Populates `nowDate` and `nowMinuteOfDay` from `clockProvider` on `loadTimetable`, `retry`, `reverseRoute`, and new `refreshLiveAlerts()` intent (only reduces state when `nowDate` or `nowMinuteOfDay` actually changed to avoid unnecessary recompositions!).
- `App.kt` runs a lightweight `LaunchedEffect(Unit) { while (true) { delay(30_000L); viewModel.refreshLiveAlerts() } }` scoped to the `AppRoute.Timetable` composable lifecycle.

## Risks / Trade-offs

- **Multiple pulsing animations inside `LazyColumn`** → Mitigated by hoisting a single `rememberInfiniteTransition` in `TimetableScreen` and passing `pulseProgress: Float` into `CompactExpandableTrainCard`.
- **Both `<1h` departing soon AND Friday/holiday restriction on the same train** → Mitigated by keeping `DEPARTING_SOON` emerald highlight active while rendering `secondaryRestrictionText` cleanly alongside it so neither urgent warning is lost.
- **Future travel date selected (e.g. tomorrow)** → `isToday == false` suppresses `<1h` countdown alerts cleanly while preserving red `"لا يعمل الجمع والأجازات"` banners on restricted trains.
