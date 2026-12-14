# train-timetable Specification

## Purpose

Provides offline Egyptian National Railways station-to-station train timetables queried from the bundled catalog, presenting scannable compact train cards with verified or distance-calculated ticket fares that expand on tap for full route direction and non-urgent notes.

## Requirements

### Requirement: Offline directional timetable query and fare calculation
The system MUST query trains running from the selected departure station to the arrival station offline from `tut` enforcing stop-order direction (`td1.id < td2.id`), applying the active Search filters (train classes, time-of-day window, and Friday/holiday flag), calculating journey duration with overnight wrap-around, and resolving ticket fares from `sure_price` first with a piecewise `profiles_coeffs` and `sections` distance fallback.

#### Scenario: Directional offline query returns ordered matching trains with calculated fares
- **GIVEN** the traveler searches offline from `القاهرة` to `الإسكندرية` with active class, time-of-day, and holiday filters
- **WHEN** the Timetable screen queries the bundled railway catalog
- **THEN** only trains visiting the departure stop before the arrival stop (`td1.id < td2.id`) matching the active filters MUST be returned ordered by departure time
- **AND** each train MUST include resolved departure/arrival times, overnight-safe duration, intermediate stop count, and ticket fare in `ج.م` from `sure_price` or distance-formula fallback

#### Scenario: Route with zero matching trains or local database error displays clear Arabic feedback
- **GIVEN** the traveler opens the Timetable screen offline
- **WHEN** zero trains match the selected stations and filters, or reading the bundled catalog fails
- **THEN** the screen MUST display a dark RTL Arabic empty state when no trains match, or an `#EF4444` error banner with an `إعادة المحاولة` retry action on failure

### Requirement: Compact train card default view
The system MUST render each train in the dark RTL Timetable list (`#0E141D` background, `#161C25` card surface, `8dp` corners) in a compact collapsed state by default showing train number, class name, a single ticket price in `ج.م`, departure and arrival times, journey duration, and stop count, with strictly no platform (`رصيف`) labels, no duplicate price labels, and no expand chevron icon.

#### Scenario: Train cards render compactly by default without clutter
- **GIVEN** the Timetable screen has loaded matching trains for the selected route
- **WHEN** the train list is rendered initially
- **THEN** every train card MUST appear collapsed showing train number, train class badge, one fare label in `ج.م`, departure time, arrival time, duration, and stop count (`مباشر` or `<N> محطة`)
- **AND** the compact view MUST NOT render platform numbers (`رصيف`), duplicate price labels, non-urgent route notes, or an expand chevron icon

### Requirement: Tap-to-expand route details and non-urgent notes
The system MUST toggle a train card between compact and expanded states when the traveler taps the card, revealing the train's full origin-to-destination route direction, non-urgent train notes, multi-cabin fare breakdown when available, and a route-details action without leaving the Timetable screen until explicitly tapped.

#### Scenario: Tapping a compact train card reveals full route direction and non-urgent notes
- **GIVEN** a train card is displayed in its compact collapsed state on the Timetable screen
- **WHEN** the traveler taps the train card
- **THEN** the card MUST expand inline to show the train's full origin-to-destination direction (`خط السير والوجهة`), any non-urgent route notes, and cabin fare options when multiple classes exist
- **AND** tapping the card again MUST collapse it back to its compact default view

#### Scenario: Reversing route direction in the timetable header reloads the opposite timetable offline
- **GIVEN** the traveler is viewing trains from `القاهرة` to `الإسكندرية` on the Timetable screen
- **WHEN** the traveler taps the swap button in the Timetable route header
- **THEN** the departure and arrival stations MUST swap immediately and reload the offline timetable for `الإسكندرية` to `القاهرة`
