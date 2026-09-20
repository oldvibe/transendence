# M5 — Frontend features

> Owner of what users actually see and click: shared UI components and the first real
> feature pages (cities, matches). Read [`00-conventions.md`](00-conventions.md) first.

## You own

| Area | Paths |
|---|---|
| Shared components | `atlas-web/src/app/shared/` — place-card, match-card, filters, paginator, map-view… |
| Feature pages | `atlas-web/src/app/features/cities/`, `atlas-web/src/app/features/matches/` (you own these two; hotels/restaurants and later pages get assigned when their phase starts) |
| UI states | loading / empty / error states on every page |

## Your phase-3 deliverables (week 2)

- [ ] `shared/` components ready and reused across pages
- [ ] Cities list + city detail page on real API data
- [ ] Matches list + match detail (with nearby hotels/restaurants/transport tabs)
- [ ] **Vertical slice complete:** register → cities → city detail → matches → save to trip
- [ ] TestBed tests for shared components with inputs/outputs
- [ ] Every page: loading / empty / error states

## Dependencies

- **From M4:** `AuthService`, guards, layout, routing, HTTP patterns.
- **From M3:** cities/matches/hotels endpoints and filter parameter names — your UI must send exactly the agreed params (`?cityId=&minStars=&…`) and parse the standard pagination shape.
- **To everyone:** shared components are the design system; changes are announced in the channel.

## The vertical slice (your headline deliverable)

```
register → cities → city detail → matches → save to trip
```

This proves the whole platform end-to-end. Every dependency you have (M1 contracts,
M2 auth, M3 data, M4 foundation) must line up for it to work.

## Watch out for

- Formatting values (distances in km, ratings 4.4/5) — agree precision with M3, don't guess.
- Never call the backend directly in dev — always through the proxy (`proxy.conf.json`).
- Component tests via TestBed for anything with `@Input()`/`@Output()`; Playwright E2E comes later for the slice.
