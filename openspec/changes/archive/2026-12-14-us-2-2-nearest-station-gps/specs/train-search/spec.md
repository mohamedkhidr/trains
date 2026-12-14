# Spec Delta

## ADDED Requirements

### Requirement: Nearest departure station via GPS
The system MUST display an emerald `"أقرب محطة لموقعي"` action pill inside the departure station (`محطة القيام`) field on the dark RTL Search card that requests location permission, reads the device GPS coordinates offline, selects the closest displayable railway station from `tut` using Haversine distance, persists the selection, and displays clear Arabic feedback for loading or error states.

#### Scenario: Location permission granted auto-selects closest railway station offline
- **GIVEN** the traveler is on the Search screen offline with displayable stations loaded
- **WHEN** the traveler taps `"أقرب محطة لموقعي"` and grants location permission
- **THEN** the chip MUST show an inline loading state while acquiring the device's coordinates
- **AND** once coordinates are obtained, the departure station (`محطة القيام`) MUST update immediately to the closest displayable station by Haversine distance
- **AND** the updated departure station MUST be persisted locally alongside an inline Arabic distance confirmation

#### Scenario: Location permission denied displays clear Arabic guidance
- **GIVEN** the traveler taps `"أقرب محطة لموقعي"` on the Search card
- **WHEN** location permission is denied by the traveler or operating system
- **THEN** the departure station MUST remain unchanged
- **AND** an inline Arabic error banner in `#EF4444` styling MUST inform the traveler that location permission is required to detect the nearest station

#### Scenario: Location services disabled or fix unavailable fails gracefully
- **GIVEN** the traveler has granted location permission
- **WHEN** device location services (GPS) are turned off or no location fix can be obtained
- **THEN** the loading state MUST stop cleanly and the departure station MUST remain unchanged
- **AND** an inline Arabic error message in `#EF4444` styling MUST prompt the traveler to enable GPS or try again without crashing
