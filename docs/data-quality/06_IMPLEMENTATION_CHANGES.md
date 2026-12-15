# Implementation changes

Date: 2026-12-15.

## Database: `V30__correct_catalog_data.sql`

Older migrations are unchanged.

- New columns: `cities.stadium_lat`, `stadium_lon`, `stadium_status`; `matches.demo`; `listed` on hotels, restaurants, places and transport.
- Now optional: hotel price and address, restaurant price level and address, transport duration.
- 46 rows corrected in place, 56 hidden, 66 added. No hotel, restaurant, place, transport, match, city or trip row is deleted.

### Data that the migration overwrites

Run a backup first if the team edited the seeded rows by hand:

- prices, ratings, stars, addresses, descriptions, names and positions of the seeded rows;
- the French and Arabic texts of the seeded hotels, restaurants, places and transport (deleted, then written again for places and transport);
- city descriptions and stadium names.

A city image set by hand is kept. Going back to V29 needs the backup.

## API

Only additions, and some values that can now be null:

| Response | Change |
|---|---|
| City detail | new `stadiumLat`, `stadiumLon`, `stadiumStatus` (`OPERATIONAL`, `UNDER_CONSTRUCTION` or null) |
| Match | new `demo` |
| Hotel | `pricePerNight` and `address` can be null |
| Restaurant | `priceRange` and `address` can be null |
| Transport | `price` and `durationMin` can be null |
| Lists | hidden rows are left out |
| Detail by id | hidden rows still answer |
| Add to a trip | a hidden row answers 404; items saved earlier stay |

Price and rating filters still exist in the API. They return nothing until real values exist.

## Site

- "See on Google Maps" on hotels, restaurants and places, through one shared function.
- The stadium marker and link use the stadium position. The city photo is no longer used as a photo of the stadium.
- Price and rating sorts, and the rating filter, were removed because every value is unknown.
- City pages list the closest hotels and restaurants first.
- "Price unavailable", "straight line", "Under construction" and "Planned capacity" wording in English, French and Arabic.
- Photo credits, and "© OpenStreetMap contributors" in the footer.
- The home page trip example uses real names instead of an invented hotel.
- Arabic pages show street numbers in the right order.
