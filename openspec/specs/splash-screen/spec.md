# splash-screen Specification

## Purpose

Provides a branded, dark-themed Arabic RTL launch screen for the Egyptian National Railways app that initializes the bundled offline railway database before transitioning the traveler to the Search screen.

## Requirements

### Requirement: Branded Henschel splash presentation
The system MUST display the Henschel locomotive front-face artwork centered seamlessly on the dark background (`#0E141D`) with no visible border, frame, or checkerboard artifact, accompanied by the Arabic brand title (`سكك حديد مصر`), subtitle (`المنظومة الرقمية لحركة القطارات`), and tagline (`دليلك الذكي لمواعيد الرحلات والخطوط اليومية`) in RTL layout.

#### Scenario: First render on app launch
- **GIVEN** the traveler launches the application on Android or iOS
- **WHEN** the splash screen is rendered
- **THEN** the screen MUST use the `#0E141D` dark background in RTL layout direction
- **AND** the Henschel locomotive front-face icon MUST appear centered with subtle emerald ambient glow and no visible frame
- **AND** the Arabic title `سكك حديد مصر` with its emerald dot accent, subtitle, and tagline MUST be visible

### Requirement: Staged offline initialization progress
The system MUST initialize the bundled offline railway database during splash display while showing a smooth emerald progress bar, percentage (`0%` to `100%`), and Arabic initialization status text without displaying any platform (`رصيف`) references.

#### Scenario: Offline database initializes successfully
- **GIVEN** the device has no network connection
- **WHEN** the splash screen runs offline database preparation and verification
- **THEN** the progress bar and percentage label MUST advance smoothly up to `100%`
- **AND** the status text MUST reflect offline loading stages ending in `جاهز للانطلاق` without requiring internet access

#### Scenario: Subsequent launch with database already copied
- **GIVEN** the bundled railway database was already copied and verified on a prior launch
- **WHEN** the traveler opens the app again
- **THEN** the system MUST skip re-copying the database, verify readiness quickly, and complete splash initialization cleanly

### Requirement: Automatic transition to Search screen
The system MUST automatically navigate from the splash screen to the Search screen once offline database initialization reaches completion, removing the splash screen from the back stack.

#### Scenario: Successful transition clears splash from back stack
- **GIVEN** offline database initialization has completed at `100%`
- **WHEN** the splash transition triggers
- **THEN** the app MUST navigate to the Search screen
- **AND** pressing the system back button from the Search screen MUST NOT return to the splash screen

### Requirement: Initialization failure recovery
The system MUST display a clear Arabic error state with a retry action (`إعادة المحاولة`) if offline database preparation fails, allowing the traveler to re-attempt initialization without restarting the app.

#### Scenario: Database preparation fails and traveler retries
- **GIVEN** copying or verifying the bundled railway database fails with an I/O or integrity error
- **WHEN** the error is reported to the splash screen
- **THEN** the splash screen MUST stay visible, display an Arabic error message in `#EF4444` error styling, and show a retry button (`إعادة المحاولة`)
- **AND** tapping retry MUST restart offline initialization from the beginning

### Requirement: Henschel app launcher icon
The application MUST use the Henschel locomotive front-face artwork on `#0E141D` as the installed app launcher icon on both Android (including adaptive icon masks) and iOS.

#### Scenario: Installed app displays Henschel icon on home screen
- **GIVEN** the application is installed on an Android or iOS device
- **WHEN** the traveler views the app in the device launcher or home screen
- **THEN** the app icon MUST render the Henschel locomotive front-face artwork centered on `#0E141D` without clipping key locomotive details

### Requirement: Seamless native-to-Compose splash icon handoff
When the traveler opens the app from its launcher icon, the native OS launch screen MUST display the Henschel locomotive icon centered on `#0E141D` and transition smoothly into the Compose splash screen's centered Henschel icon without a white flash or abrupt visual break.

#### Scenario: Launching from app icon links seamlessly into Compose splash
- **GIVEN** the traveler taps the Henschel app launcher icon on Android or iOS
- **WHEN** the operating system opens the native launch screen and hands off to the Compose UI
- **THEN** the native launch screen MUST show the Henschel locomotive centered on `#0E141D`
- **AND** the transition into the Compose splash screen MUST reveal the matching centered Henschel icon and loading progress bar smoothly on `#0E141D` with no white flash
