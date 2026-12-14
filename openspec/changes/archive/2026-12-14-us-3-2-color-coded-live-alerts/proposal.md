# Proposal

Refs #8 — `[US-3.2] Color-Coded Live Alerts`

## Why

Travelers scanning a dense list of trains on the Timetable screen need urgent notices—especially trains departing in under an hour and trains that do not operate on Fridays or public holidays (`101` trains in `tut.db`)—to jump out visually by color without cluttering the compact view with non-urgent route notes. Adding offline device-clock live alerts directly onto `TimetableScreen` lets commuters catch imminent trains and avoid holiday-restricted services at a glance.

## What Changes

- **Offline Device-Clock Provider & Live Alert Evaluator (`shared/`):**
  - Add `TimetableClockProvider` (`SystemTimetableClockProvider` reading local date & minute-of-day from `kotlinx-datetime` offline) and pure-Kotlin `TimetableAlertEvaluator` classifying each train card's live alert state (`DEPARTING_SOON`, `HOLIDAY_RESTRICTION`, `NONE`) plus formatted remaining departure text (`"ينطلق بعد X دقيقة"`, `"ينطلق بعد X س Y د"`, `"غادر بالفعل"`).
- **Orbit MVI Live Clock Tracking (`shared/`):**
  - Extend `TimetableState` and `TimetableViewModel` with `nowDate` / `nowMinuteOfDay` refreshed on load and via `refreshLiveAlerts()` so `<1h` departing-soon countdowns update live while the Timetable screen is open.
- **Color-Coded Alert Borders & Strips (`composeApp/`):**
  - **Green Border + Pulsing Green Dot:** Trains departing in `0..59` minutes on today's travel date display an emerald `#10B981` card border and a compact top strip with an animated pulsing green dot merged with `"مغادرة قريباً (ينطلق بعد ...)"`.
  - **Red Border:** Trains with Friday/holiday operating restrictions (`!runsOnFridays || !runsOnHolidays`) display a `#EF4444` card border and a compact `"لا يعمل الجمع والأجازات"` top strip.
  - **Non-Urgent Notes Separation:** Route/service notes (such as `"طريق منوف"`, `"يقوم من كفر داود"`, `"فرنساوي"`) stay strictly hidden in compact view and appear only when the card is expanded, alongside non-urgent remaining time (`>= 1h` or already departed).

## Capabilities

### New Capabilities
<!-- None — extends the existing train-timetable capability. -->

### Modified Capabilities
- `train-timetable`: Adds color-coded urgent live alert borders/banners (green `<1h` pulsing departure notice, red Friday/holiday restriction notice) while keeping non-urgent route notes hidden in compact view.

## Scope & Impact

- **In Scope:**
  - `shared/`: `TimetableClockProvider`, `TimetableAlertEvaluator` (`TrainCardAlert`, `TrainAlertKind`, `evaluateTrainAlert`), `TimetableContract`/`TimetableViewModel` live clock wiring, Koin DI registration, and unit + `orbit-test` coverage.
  - `composeApp/`: Pulsing emerald `<1h` banner & border, `#EF4444` Friday/holiday restriction banner & border, expanded non-urgent remaining-time caption, and 30-second periodic `refreshLiveAlerts()` lifecycle ticker in `TimetableScreen.kt` & `App.kt` (Android & iOS).
- **Out of Scope:**
  - Visual dimming and `"غير متاح اليوم"` badges for trains unavailable on the selected travel date (deferred to `US-3.3`, Issue `#9`).
  - Quick schedule filter chips (`الكل`, `الأسرع`, `الأفخم`, `الدرجة`) (deferred to `US-3.4`, Issue `#10`).
  - Push notifications or background alarm scheduling.
