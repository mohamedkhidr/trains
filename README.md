# Egypt Trains (ENR) — KMM Starter

Offline-first **Kotlin Multiplatform Mobile (KMM)** + **Compose Multiplatform** app for Egyptian National Railways (Android & iOS), configured for **GitHub Issues + OpenSpec** spec-driven development.

## Structure
- `shared/` — Shared KMM domain models, platform abstractions, and `commonTest` unit tests.
- `composeApp/` — Shared Compose Multiplatform UI (**Nile Rail Executive** dark RTL theme) + Android & iOS entry points.
- `iosApp/` — Xcode SwiftUI host project for iOS.
- `openspec/` — OpenSpec `2.x` workspace (`project.md`, `config.yaml`, `specs/`, `changes/`).
- `.github/` — User Story & Bug Issue templates, PR template, and CI workflow.
- `tut` — Bundled SQLite 3 railway schedule, station, and fare database.

## Spec-Driven Workflow
1. Open a GitHub Issue using the **User Story** template (e.g., `us-1-1-splash-screen`).
2. Create the change spec under `openspec/changes/<feature-id>/` (`proposal.md`, `specs/`, `tasks.md`).
3. Validate specs:
   ```bash
   openspec validate --all
   ```
4. Implement in `shared/` and `composeApp/`, check off `tasks.md`, and run tests:
   ```bash
   ./gradlew :shared:testDebugUnitTest :composeApp:assembleDebug
   ```
5. On macOS, open `iosApp/iosApp.xcodeproj` in Xcode to build and run on iOS.
