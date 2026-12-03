# M3 and Trips — evaluation checklist

This records the state of the backend work; it does not claim official module
points. The subject PDF and a working frontend demonstration are still needed
to establish which modules satisfy the evaluation criteria.

- [x] Limit trip dates to 366 inclusive days to bound the generated day list.
- [x] Add service tests for trip ownership, invalid dates and NOTE references.
- [x] Test trip item cross-city checks, ordering and concurrent updates against PostgreSQL.
- [x] Test unauthenticated access, trip ownership and wrong-city hotel over HTTP with PostgreSQL.
- [x] Localize Trips catalog names and verify optional item fields can be cleared with PATCH.
- [ ] Complete and demonstrate the frontend integration: cities, matches, restaurant search, hotel/place/transport lists and Trips are connected; the full browser journey remains to be verified.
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
