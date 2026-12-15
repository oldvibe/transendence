# Test and validation report

Date: 2026-12-15. Everything ran on one development machine. GitHub CI has not run on these changes yet.

| Check | Result |
|---|---|
| Backend tests (`./mvnw test`) | 339 passed, 0 failed |
| Frontend tests (`ng test`) | 131 passed, 0 failed |
| Frontend production build | Succeeds, with the bundle size warnings |
| Fresh install: 30 migrations on an empty database, then start | Succeeds |
| Upgrade: V29 to V30 on a disposable copy of a development database, then start | Succeeds |
| Same number of shown rows after fresh install and upgrade | 38 hotels, 34 restaurants, 30 places, 10 transport, 12 matches, 6 cities |
| Users, trips and trip items after the upgrade | Unchanged (4, 1 and 3) |
| Trip that saved a hotel hidden by V30 | The item is kept and still shows its name |
| 15 pages, 3 languages, desktop and mobile widths, in Chrome | No console error, failed request, broken image, sideways scroll, missing translation or "null" text |
| Google Maps link of every hotel, restaurant and place card | 102 checked against the API position, 0 wrong |

## What the new tests cover

- V30 keeps every old id, leaves no invented price or rating, and leaves no address equal to a name.
- Every shown position is near its own city; no duplicate name in a city; all fixtures are marked as samples.
- Hidden rows are left out of lists, readable by id, kept in old trips, and cannot be added to a trip.
- Hotels without a price are stored, and skipped by price filters.
- A restaurant without a price range or rating no longer breaks the response.
- Map links: right order of coordinates, no link when the position is unknown.
- The stadium marker uses the stadium position and no city photo.
- The sample label appears only on sample fixtures.

City and cuisine filters, pagination, sorting and translations were already covered by existing tests, which still pass.

## Not checked

- The pins were not compared with Google's own listings, and nobody visited the places.
- Firefox and Safari.
- Screen readers.
