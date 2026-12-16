# Football data report

Date: 2026-12-15.

## What is known about the 2030 World Cup

| Fact | Source |
|---|---|
| Hosts: Morocco, Portugal and Spain, with one centenary match each in Uruguay, Argentina and Paraguay | https://inside.fifa.com/tournament-organisation/world-cup-2030 |
| Centenary matches on 8 and 9 June, opening matches on 13 and 14 June, final on 21 July 2030 | https://www.skysports.com/football/news/13565160/world-cup-2030-dates-schedule-hosts-stadiums-and-how-qualification-works |
| Fixtures, groups, qualified teams and the venue of the final | No official publication found |

## What the application contained

The 12 fixtures were invented: teams, dates, groups and stages. The "final" was on 14 July 2030,
which is not the announced date. All 7 group matches were in group "A".

## What changed

- `matches.demo` is true for the 12 rows and the API returns `demo`.
- Match cards, the match list and the match page say "Sample fixture" in three languages.
- The invented group was removed.
- Team names now have French and Arabic translations.
- No score, squad, line-up or goal was added. A match without a recorded score shows "— : —", never 0–0.

The sample fixtures stay because the match pages, filters and trips need rows to be shown in
a demo. When FIFA publishes the schedule, real matches must be added with `demo = false`.

## Stadiums

See the first table of `01_DATA_ACCURACY_AUDIT.md`. The Casablanca stadium is shown as "Under
construction" with a "Planned capacity". Sources give 2027, 2028 and 2029 as its completion
year, so the site shows none. The Fez capacity is not shown because sources disagree too much.
