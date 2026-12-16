# AtlasMatch — Trips: Contract & Items

Status: draft for the backend owner. Trips had no endpoints in the project contract, so this document defines them. It follows the existing API conventions: base path `/api/v1`, UUID ids, camelCase JSON, ISO-8601 dates, DTOs only (never entities), and the standard error and pagination shapes.

## 1. What a trip is

On the backend, a trip is data: a personal plan owned by one user, for one city, over a range of dates. On the frontend, it is the screen where the visitor sees everything they saved, organised by day. The goal is that a visitor opening a trip immediately knows when the match is, where they sleep, and what each day holds.

A trip is made of:

- **Trip**: title, city, start date, end date, owner.
- **Days**: one per date in the range. They are derived from the dates, not created by hand.
- **Items**: what the user saved into the trip, each placed on a day.

## 2. Agreed items

Five item types are agreed.

| Type | Points to | Notes |
| --- | --- | --- |
| MATCH | A match | The anchor of the trip. |
| HOTEL | A hotel | See the open point on multi-night stays below. |
| RESTAURANT | A restaurant |  |
| PLACE | A place | Tourist spots that belong to a city. Can be saved into a trip. |
| NOTE | Nothing | Free text written by the user. |

Rules that apply to every item:

- An item must belong to the same city as the trip. Adding a hotel, restaurant, place or match from another city is rejected with a clear error.
- An item carries the user's own date, optional time and optional note.
- A place is a normal item. It shows less information than a hotel (no price or rating in the current endpoints), so its card in the timeline is simpler: image, name and short subtitle. The place subtype (attraction, fan zone, event, station) may be included as an optional field for the frontend to use for an icon, but nothing depends on it.

## 3. Endpoints

All trip endpoints require authentication and are scoped to the owner. Asking for another user's trip behaves like a missing trip.

### Trips

| Operation | Endpoint | Returns |
| --- | --- | --- |
| Create trip | POST /api/v1/trips | 201 with the trip detail |
| List my trips | GET /api/v1/trips?cityId=&page=&size= | Page of trip summaries |
| Get trip | GET /api/v1/trips/{tripId} | Trip detail |
| Update trip | PATCH /api/v1/trips/{tripId} | Trip detail |
| Delete trip | DELETE /api/v1/trips/{tripId} | 204 |

The optional cityId filter on the list serves the "Add to trip" picker, which only needs trips in the city of the item being saved.

### Trip items

| Operation | Endpoint | Returns |
| --- | --- | --- |
| Add item | POST /api/v1/trips/{tripId}/items | 201 with the item |
| Update item | PATCH /api/v1/trips/{tripId}/items/{itemId} | The item |
| Remove item | DELETE /api/v1/trips/{tripId}/items/{itemId} | 204 |

## 4. Responses (DTOs)

### Trip summary (card in the My trips list)

| Field | Notes |
| --- | --- |
| id, title |  |
| cityId, cityName | City name in the requested language (EN, FR or AR) |
| startDate, endDate | Dates only, no time |
| nextMatch | Nullable. Teams, kickoff and stadium of the match saved in the trip, so the card can show it without loading the whole trip |
| hotelName | Nullable |
| itemCount | Number of saved items |

### Trip detail (the trip page)

| Field | Notes |
| --- | --- |
| id, title, cityId, cityName, startDate, endDate |  |
| days | One entry per date in the range, including empty days, ordered by date |
| days\[\].date |  |
| days\[\].items | Ordered list of trip items |
| updatedAt |  |

### Trip item

| Field | Notes |
| --- | --- |
| id |  |
| type | MATCH, HOTEL, RESTAURANT, PLACE or NOTE |
| refId | Id of the match, hotel, restaurant or place. Null for a NOTE |
| title, subtitle, imageUrl | Resolved by the backend in the requested language, so the frontend makes no extra call per item |
| placeType | Optional. Only for PLACE items |
| date | The day the item is placed on |
| time | Nullable |
| position | Order within the day |
| note | The user's own text, nullable |

## 5. Requests

| Request | Required fields | Optional fields |
| --- | --- | --- |
| Create trip | title, cityId, startDate, endDate |  |
| Update trip |  | title, startDate, endDate |
| Add item | type, refId (not for NOTE), date | time, note |
| Update item |  | date, time, note, position |

## 6. Validation and errors

Errors use the standard error shape. Proposed cases:

- End date before start date: VALIDATION_ERROR with a field error.
- An end date more than 7 days after the start date: TRIP_TOO_LONG. A new start date before today: TRIP_START_IN_PAST.
- Item date outside the trip's date range: VALIDATION_ERROR.
- Item reference does not exist, or belongs to another city: a specific error code, not a generic 400.
- Trip or item not found, or owned by someone else: 404.

## 7. Open points for the backend owner

These were proposed but not yet confirmed.

1. **Hotel stays.** A hotel covers several nights. Proposal: one HOTEL item carrying a check-in and check-out date, rather than one item per night, so the trip header can show a stay such as "Hotel X, 3 nights".
2. **Empty days.** The backend returns every date in the range, so the frontend does not have to build the calendar.
3. **Changing trip dates.** Items that fall outside the new range need a rule: reject the change, or move or remove them.
4. **Reordering.** Moving an item to another day or position is a PATCH of date and position. Proposal: the backend renumbers the other items.
5. **Transport legs** (for example Hotel to Stadium by tram) are not part of this contract. They depend on transport data that is not modelled yet. An optional field can be added to the item later without breaking the contract.
6. **Completeness** (hotel, match and transport present) is computed by the frontend from the items. No backend field is needed.

## 8. Process

Per the project rules, this contract change must be announced in the team channel before merging. The trips module also needs an assigned owner before phase 4 starts, and it needs a new Flyway migration (appended, never editing a merged one).

## 9. What comes next

The frontend work starts from this contract: the trip detail page first (a summary header with city, dates, hotel and match, then the days), then the trip card in the My trips list, the timeline item, and the add-to-trip picker.
