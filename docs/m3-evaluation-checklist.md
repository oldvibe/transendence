# M3 and Trips — evaluation checklist

This records the state of the backend work; it does not claim official module
points. The subject PDF and a working frontend demonstration are still needed
to establish which modules satisfy the evaluation criteria.

- [x] Limit trip dates to 366 inclusive days to bound the generated day list.
- [x] Add service tests for trip ownership, invalid dates and NOTE references.
- [x] Test trip item cross-city checks, ordering and concurrent updates against PostgreSQL.
- [x] Test unauthenticated access, trip ownership and wrong-city hotel over HTTP with PostgreSQL.
- [x] Localize Trips catalog names and verify optional item fields can be cleared with PATCH.
- [x] Verify a browser journey through city, restaurant search, registration, login, trip creation, and note creation, editing and reordering.
- [ ] Complete broader frontend acceptance checks for hotel/place/transport lists, mobile layouts and catalog detail views.
- [x] Apply and validate Flyway V1–V15 in a fresh isolated PostgreSQL schema.
- [ ] Verify current CI for the final commit and the deployed application.
- [ ] Map the finished work to the official subject modules and their exact requirements.

Items marked done describe code and test additions, not a claim that the whole
feature has passed evaluation. Record the test run and environment in the handoff.

## Verification on 2026-12-03

- The backend suite covers PostgreSQL concurrent item creation, cross-city rejection, item reordering, French city and restaurant names, Arabic fallback and clearing optional item fields.
- Restaurant search has frontend tests for filters, sorting, pagination and errors. Chrome rendered city cards and restaurant search; API smoke checks covered catalog and a temporary authenticated trip through the proxy.
- Trips and item choices are paginated. The full browser interaction, catalog detail views, and match-lineup data still require verification or product work.
- A shared-platform release still needs its own checks, including HTTPS, legal pages, live CI and the official module evaluation.
- Latest local verification: backend `./mvnw -B -ntp verify` passed 190 tests; frontend build and 31 tests passed. `make verify` passed against the Compose stack. Headless Chrome rendered cities, restaurant search and catalog cards; proxy smoke checks covered four catalog categories and authenticated Trips including French city names and clearing item fields. The temporary account and trip were deleted.
- The frontend build reports an initial bundle budget warning. The full authenticated browser journey, item editing on mobile, browser console and the final CI run have not been verified. Match detail still exposes `UNAVAILABLE` lineup status; the draft extension is not complete. Trips translations use the available catalog translation rows and fall back to English; user-authored notes are not translated.

## Verification on 2026-12-07

- Backend `./mvnw -B -ntp verify`: 254 tests passed. Frontend production build passed with bundle/style budget warnings; 50 frontend tests passed.
- Headless Chrome against a fresh isolated Compose stack exercised a city, its restaurant search and city filter, registration, login, trip creation, two notes, editing and reordering, and rendered match detail sections. The isolated database was discarded after the test.
- Profile avatar upload remains available; catalog upload endpoints and the associated admin interface were removed. Existing public catalog media remains readable.
- Match details display stored goals, lineups, squads and database-derived team history; lineup classification remains unavailable and stored squads are not verified official tournament rosters.
- The final CI run, deployed application, remaining browser acceptance checks and subject evaluation still need separate verification.

## Verification on 2026-12-13

- Fixed trip item ordering: moving an item to another day without a `position` left a gap (the item got position n+1 instead of n), so later appends could get duplicate positions. `TripItemOrderingTest` covers it against PostgreSQL. The trips page now reorders by row index, so trips saved before the fix with gaps can still be reordered.
- Match list pages now fetch both team references with the page, so mapping no longer runs extra queries for each match.
- Catalog page cancels an older search when a new one starts (as the restaurant page already did).
- Readability cleanup and Javadoc/TSDoc for the M3 catalog and Trips code. Removed code with no references: `MatchMapper.toDto(match, cityTranslation)`, four `CatalogTranslation` fallback helpers, `TripItemRepository.countByTripId`, and the frontend `TripsService` stub. No API route, parameter, JSON field or migration changed. The only text change is the message for `TRIP_ITEM_OUTSIDE_DATES` on trip update; its code and status stay the same.
- Backend `./mvnw -B -ntp verify`: 313 tests passed, including `CatalogJourneyTest` and `FreshMigrationTest`. Frontend: 56 tests passed and the production build succeeded, with the existing bundle/style budget warnings.
- Not verified: a browser run of the changed pages and the deployed stack. The running Compose stack was not rebuilt.
