# Egypt Trains (ENR) — Project Specification & Architecture

`openspec/project.md` is the single source of truth for the architecture, tech stack, design system, database contract, and GitHub Issues + OpenSpec workflow.

---

## 1. Overview
An offline-first **Kotlin Multiplatform Mobile (KMM)** application for **Egyptian National Railways (ENR)** train schedules, route discovery, fare calculation, and live community status, targeting **Android** and **iOS** from a shared Kotlin + Compose Multiplatform codebase.

---

## 2. Tech Stack & Modules
- **Language:** Kotlin Multiplatform (`2.1.10`)
- **UI Framework:** Compose Multiplatform (`1.7.3` / Material 3)
  - Shared UI in `composeApp/src/commonMain`
  - Android entry in `composeApp/src/androidMain` (`MainActivity`)
  - iOS entry in `composeApp/src/iosMain` (`MainViewController`) + SwiftUI wrapper in `iosApp/`
- **Architecture (MVI):** Orbit MVI (`orbit-core`, `orbit-viewmodel`, `orbit-compose`) with `ContainerHost<State, SideEffect>`
- **Dependency Injection:** Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`, `koin-android`)
- **Local Database:** Room KMP (`androidx.room:room-runtime`, KSP `room-compiler`) + `androidx.sqlite:sqlite-bundled` (`BundledSQLiteDriver`) reading `tut`
- **Networking:** Ktor Client (`ktor-client-core`, `ktor-client-okhttp` on Android, `ktor-client-darwin` on iOS, `ContentNegotiation` + `kotlinx-serialization-json`)
- **Navigation & Utilities:** JetBrains `navigation-compose` (type-safe `@Serializable` routes), `kotlinx-datetime`, `kotlinx-serialization-json`
- **Domain & Data Layer:** `shared/` module (`commonMain`, `androidMain`, `iosMain`, `commonTest`) including `expect`/`actual` bridges for GPS & Speech-to-Text
- **Testing:** `kotlin-test`, `kotlinx-coroutines-test`, `orbit-test` (`commonTest`), and GitHub Actions CI
- **Build System:** Gradle Kotlin DSL (`*.gradle.kts`) with Version Catalog (`gradle/libs.versions.toml`) and KSP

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
