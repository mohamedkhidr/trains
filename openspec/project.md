# Egypt Trains (ENR) — Project Specification & Architecture

`openspec/project.md` is the single source of truth for the architecture, tech stack, design system, database contract, and GitHub Issues + OpenSpec workflow.

---

## 1. Overview
An offline-first **Kotlin Multiplatform Mobile (KMM)** application for **Egyptian National Railways (ENR)** train schedules, route discovery, fare calculation, and live community status, targeting **Android** and **iOS** from a shared Kotlin + Compose Multiplatform codebase.

---

## 2. Tech Stack & Modules
- **Language:** Kotlin Multiplatform (`2.1.x`)
- **UI Framework:** Compose Multiplatform (`1.7.x` / Material 3)
  - Shared UI in `composeApp/src/commonMain`
  - Android entry in `composeApp/src/androidMain` (`MainActivity`)
  - iOS entry in `composeApp/src/iosMain` (`MainViewController`) + SwiftUI wrapper in `iosApp/`
- **Domain & Data Layer:** `shared/` module (`commonMain`, `androidMain`, `iosMain`, `commonTest`)
- **Testing:** `kotlin.test` (`commonTest`), Compose UI tests, and GitHub Actions CI
- **Build System:** Gradle Kotlin DSL (`*.gradle.kts`) with Version Catalog (`gradle/libs.versions.toml`)

---

## 3. Repository Structure
```text
trains/
├── .github/
│   ├── ISSUE_TEMPLATE/          # User Story & Bug Report issue forms
│   ├── workflows/ci.yml         # CI pipeline (tests, Android build, OpenSpec check)
│   └── PULL_REQUEST_TEMPLATE.md
├── openspec/
│   ├── config.yaml              # OpenSpec 2.3+ spec-driven configuration
│   ├── project.md               # Single source of truth (this file)
│   ├── specs/                   # Accepted living specifications
│   └── changes/                 # Active feature changes (`us-x-y-feature/`) + `archive/`
├── shared/                      # KMM domain models, repositories, DB contracts, unit tests
├── composeApp/                  # Compose Multiplatform UI + Android & iOS entry points
├── iosApp/                      # Xcode project & SwiftUI host for iOS
├── gradle/libs.versions.toml    # Centralized dependency & plugin versions
└── tut                          # Bundled SQLite 3 railway database
```

---

## 4. Design System — "Nile Rail Executive"
Do **not** deviate from these design tokens without an approved spec change:

| Token | Value | Usage |
|---|---|---|
| `BackgroundPrimary` | `#0E141D` | App screen background |
| `SurfaceCard` | `#161C25` | Cards, bottom sheets, search container |
| `SurfaceElevated` | `#1F2937` | Input fields, dividers, secondary chips |
| `AccentEmerald` | `#10B981` | Primary CTA, active tab, verified fare badge |
| `AccentEmeraldMuted` | `#064E3B` | Subtle emerald pill backgrounds |
| `TextPrimary` | `#F9FAFB` | Headlines, station names, train numbers |
| `TextSecondary` | `#9CA3AF` | Metadata, stop counts, subtitles |
| `WarningAmber` | `#F59E0B` | Holiday/Friday restriction warnings |
| `ErrorCoral` | `#EF4444` | Validation & error states |
| `CornerRadius` | `8.dp` | Standard radius for cards, buttons, inputs, chips |
| `Typography` | `IBM Plex Sans` | Primary font family (Arabic + Latin) |
| `DefaultLayoutDirection` | `RTL (Arabic)` | Default Arabic UI with bilingual AR/EN support |

---

## 5. SQLite Database Contract (`tut`)
The bundled SQLite database [tut](../tut) (`user_version = 301`) contains:
- **`stations` (678 rows):** `id`, `ar_stationname`, `ar_normalized`, `en_stationname`, `lat`, `lng`, `disp`.
  - Use `ar_normalized` for Arabic autocomplete (`أ/إ/آ → ا`, `ى → ي`, `ة → ه`).
- **`section_list` (33 rows) & `sections` (1,438 rows):** Railway corridors (`sectionid` 1–33) and cumulative station distance (`dist` in km).
- **`classes` (10 rows):** Bilingual train classes (`ar_classname`, `en_classname`).
- **`travels` (790 rows):** Train services (`travelname`, `classid`, `info`, `info_en`, `sectionid`, `profiles`, `forum`) plus structured flags:
  - `runs_on_fridays`, `runs_on_holidays`, `runs_eve_of_holiday`, `only_fridays_holidays`.
- **`travelsdata` (14,451 rows):** Ordered stop schedule (`travelid`, `stationid`, `note`, `profile`, `schedule`).
  - **CRITICAL:** Route direction MUST filter `td1.id < td2.id` (never `td1.schedule < td2.schedule`), because overnight trains wrap past midnight and `profile` values outside `3` and `8` use non-chronological schedule encodings.
- **`profiles` (29 rows) & `profiles_coeffs` (84 rows) & `sure_price` (609 rows):**
  - Look up verified prices in `sure_price(fromid, toid, profileid)` first; fall back to distance calculation via `profiles_coeffs` + `profiles.rounding` + `sections.dist`.

---

## 6. GitHub Issues + OpenSpec Workflow
1. **Create a GitHub Issue** using the **User Story** template (`.github/ISSUE_TEMPLATE/user_story.yml`), assigning a feature ID such as `us-1-1-splash-screen`.
2. **Author the OpenSpec Change** under `openspec/changes/<feature-id>/`:
   - `proposal.md` — Problem, scope, linked GitHub Issue (`Refs #<id>`).
   - `specs/<capability>/spec.md` — Functional & UI requirements with `Given / When / Then` scenarios.
   - `design.md` *(optional)* — Architecture/data flow notes across `shared`, Android, and iOS.
   - `tasks.md` — Ordered checklist of implementation and test steps.
   - Validate with `openspec validate <feature-id>`.
3. **Implement Step-by-Step:**
   - Read `openspec/project.md` and `openspec/changes/<feature-id>/tasks.md`.
   - Implement shared logic + unit tests (`shared/src/commonTest`) and UI (`composeApp/src/commonMain`).
   - Check off completed items (`- [x]`) in `tasks.md`.
4. **PR & Archive:**
   - Open a PR referencing `Closes #<issue>`.
   - Run `openspec archive <feature-id>` once merged/accepted.

---

## 7. Coding & UI Conventions
- **Packages:** `com.enr.trains.*` in `shared/` and `composeApp/`.
- **Design Tokens:** Always consume `NileRailTokens` / `MaterialTheme` from `composeApp/src/commonMain/kotlin/com/enr/trains/theme/NileRailTheme.kt` — never hardcode hex colors or override `8.dp` radius unless a spec explicitly updates this file.
- **RTL & Bilingual Copy:** Default UI layout is RTL Arabic; domain models expose both Arabic and English fields where available (`stations`, `classes`, `profiles`, `travels`).
- **Domain Rules from User Stories:**
  - Never display platform numbers (`رصيف`) or duplicate price labels on train cards or timelines.
  - Status/alert colors: **Green + pulsing dot** for departing in `< 1 hour`; **Red** for Friday/holiday non-operating notice or already departed; **Yellow (`#F59E0B`)** for standard remaining time.
- **Testing:** Every new domain capability in `shared/` must include unit tests in `shared/src/commonTest/`.

---

## 8. Feature Roadmap (GitHub Issues ↔ OpenSpec)

| Epic | Issue | Story | OpenSpec Change Path |
|---|---:|---|---|
| Epic 1: Onboarding & App Launch | [#1](https://github.com/mohamedkhidr/trains/issues/1) | US-1.1 — Splash Screen | `openspec/changes/us-1-1-splash-screen/` |
| Epic 2: Train Search & Filtering | [#2](https://github.com/mohamedkhidr/trains/issues/2) | US-2.1 — Station-to-Station Search & Swap | `openspec/changes/us-2-1-station-search-swap/` |
| Epic 2: Train Search & Filtering | [#3](https://github.com/mohamedkhidr/trains/issues/3) | US-2.2 — Nearest Station (GPS) | `openspec/changes/us-2-2-nearest-station-gps/` |
| Epic 2: Train Search & Filtering | [#4](https://github.com/mohamedkhidr/trains/issues/4) | US-2.3 — Search by Train Number & Voice | `openspec/changes/us-2-3-train-number-voice-search/` |
| Epic 2: Train Search & Filtering | [#5](https://github.com/mohamedkhidr/trains/issues/5) | US-2.4 — Date, Time & Holiday Filters | `openspec/changes/us-2-4-date-time-holiday-filters/` |
| Epic 2: Train Search & Filtering | [#6](https://github.com/mohamedkhidr/trains/issues/6) | US-2.5 — Station & Class Selector Modals | `openspec/changes/us-2-5-station-class-modals/` |
| Epic 3: Train Schedule & Timetable | [#7](https://github.com/mohamedkhidr/trains/issues/7) | US-3.1 — Compact Expandable Train Cards | `openspec/changes/us-3-1-compact-expandable-cards/` |
| Epic 3: Train Schedule & Timetable | [#8](https://github.com/mohamedkhidr/trains/issues/8) | US-3.2 — Color-Coded Live Alerts | `openspec/changes/us-3-2-color-coded-live-alerts/` |
| Epic 3: Train Schedule & Timetable | [#9](https://github.com/mohamedkhidr/trains/issues/9) | US-3.3 — Unavailable Trains Visibility | `openspec/changes/us-3-3-unavailable-trains-visibility/` |
| Epic 3: Train Schedule & Timetable | [#10](https://github.com/mohamedkhidr/trains/issues/10) | US-3.4 — Quick Schedule Filters | `openspec/changes/us-3-4-quick-schedule-filters/` |
| Epic 4: Train Route & Coach Specs | [#11](https://github.com/mohamedkhidr/trains/issues/11) | US-4.1 — Train Route & Stops Timeline | `openspec/changes/us-4-1-train-route-timeline/` |
| Epic 4: Train Route & Coach Specs | [#12](https://github.com/mohamedkhidr/trains/issues/12) | US-4.2 — Coach Specs & Visuals Modal | `openspec/changes/us-4-2-coach-specs-modal/` |
| Epic 5: Seat Selection & AI | [#13](https://github.com/mohamedkhidr/trains/issues/13) | US-5.1 — Interactive Seat Map | `openspec/changes/us-5-1-interactive-seat-map/` |
| Epic 5: Seat Selection & AI | [#14](https://github.com/mohamedkhidr/trains/issues/14) | US-5.2 — ENR AI Assistant | `openspec/changes/us-5-2-enr-ai-assistant/` |
