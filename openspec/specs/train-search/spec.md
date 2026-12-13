# train-search Specification

## Purpose

Provides offline station-to-station railway search on Egyptian National Railways, allowing travelers to choose departure and arrival stations from the bundled catalog, swap them with one tap, and navigate to the timetable screen.

## Requirements

### Requirement: Vertically centered station-to-station search card
The system MUST display the Search screen in dark Nile Rail Executive theme (`#0E141D` background, `#161C25` card surface, `#1F2937` elevated controls, `#10B981` emerald primary accent, `8dp` corner radius) in RTL Arabic layout with the departure (`محطة القيام`) and arrival (`محطة الوصول`) station fields vertically centered inside the main search card, with no platform (`رصيف`) references.

#### Scenario: Search screen renders in dark RTL layout
- **GIVEN** the traveler lands on the Search screen on Android or iOS
- **WHEN** the screen is rendered
- **THEN** the background MUST use `#0E141D` and the main search card MUST use `#161C25` with `8dp` corners in RTL direction
- **AND** the card header MUST display `تحديد محطتي السفر` with a status indicator and the active departure station badge
- **AND** the departure (`محطة القيام`) and arrival (`محطة الوصول`) station fields MUST be vertically centered on screen without showing any platform (`رصيف`) labels

### Requirement: Offline station catalog loading and selection
The system MUST load displayable railway stations offline from the bundled catalog (`disp = 1` only), pre-populate initial departure and arrival stations from the traveler's last saved selection or default major stations (Cairo to Alexandria), and let the traveler tap either field to choose another station.

#### Scenario: First launch loads default stations offline
- **GIVEN** the device has no network connection and no prior station selection has been saved
- **WHEN** the Search screen finishes loading stations from the bundled catalog
- **THEN** only displayable stations (`disp = 1`) MUST be available for selection
- **AND** the departure station MUST default to `القاهرة` and the arrival station MUST default to `الإسكندرية`

#### Scenario: Traveler selects a new departure or arrival station
- **GIVEN** the Search screen is displaying loaded stations
- **WHEN** the traveler taps the departure (`محطة القيام`) or arrival (`محطة الوصول`) field and chooses a station from the picker
- **THEN** the tapped field MUST update immediately to show the chosen station's Arabic name
- **AND** the updated station selection MUST be persisted locally for future launches

#### Scenario: Catalog station query fails offline
- **GIVEN** reading the bundled railway station catalog fails due to a local I/O or database error
- **WHEN** the Search screen attempts to load stations
- **THEN** the screen MUST display an Arabic error message in `#EF4444` styling with a retry action (`إعادة المحاولة`)
- **AND** tapping retry MUST re-attempt loading stations offline

### Requirement: One-tap station swap
The system MUST provide a floating circular emerald swap button (`تبديل المحطتين`) positioned between the departure and arrival station fields that immediately exchanges both selected stations on a single tap.

#### Scenario: Swapping two selected stations reverses them immediately
- **GIVEN** the departure station is `القاهرة` and the arrival station is `الإسكندرية`
- **WHEN** the traveler taps the one-tap swap button (`تبديل المحطتين`)
- **THEN** the departure station MUST immediately become `الإسكندرية` and the arrival station MUST immediately become `القاهرة`
- **AND** the swap button MUST provide visual rotation feedback and persist the swapped pair locally

#### Scenario: Swapping when one station is unset preserves the empty slot
- **GIVEN** only the departure station is selected and the arrival station is unset
- **WHEN** the traveler taps the swap button (`تبديل المحطتين`)
- **THEN** the arrival station MUST receive the previously selected departure station and the departure station MUST become unset

### Requirement: Primary search validation and timetable navigation
The system MUST provide a full-width emerald primary search button (`بحث`) that validates both stations are selected and distinct before navigating to the Timetable screen with the chosen departure and arrival stations.

#### Scenario: Valid distinct stations navigate to the Timetable screen
- **GIVEN** the traveler has selected distinct departure and arrival stations
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST navigate to the Timetable screen passing the selected departure and arrival station identifiers and names

#### Scenario: Same departure and arrival stations are rejected before navigation
- **GIVEN** the departure station and arrival station refer to the same railway station
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST NOT navigate to the Timetable screen
- **AND** an inline Arabic validation error in `#EF4444` styling MUST inform the traveler that departure and arrival stations must be different

#### Scenario: Missing station selection is rejected before navigation
- **GIVEN** either the departure station or arrival station is not selected
- **WHEN** the traveler taps the primary `بحث` button
- **THEN** the application MUST NOT navigate to the Timetable screen
- **AND** an inline Arabic validation error in `#EF4444` styling MUST prompt the traveler to select both stations
