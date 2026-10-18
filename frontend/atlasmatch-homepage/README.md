# AtlasMatch homepage prototype

A responsive Angular standalone-component prototype for the AtlasMatch Morocco football travel and fan community platform.

## Included
- Dark mode by default; optional light mode, with theme choice persisted in local storage.
- Responsive header, mobile menu, and mobile bottom navigation.
- Hero section with balanced match and city discovery paths.
- Compact mock match cards and photography-led destination cards.
- Expand/collapse for more matches and cities.
- Match detail dialog and destination detail dialog.
- Basic trip-planning prototype: add/remove destinations, saved locally in the browser.
- Community discussion preview and status toasts for not-yet-connected actions.
- Responsive layouts and reduced-motion support.

## Important prototype notes
- Match names, dates, kick-off times, stadiums, and discussion counts are illustrative, not official World Cup schedule data.
- Destination and hero photography are loaded from Unsplash URLs, so those images require an internet connection.
- Authentication, backend APIs, real itinerary dates, map data, and discussion threads are not connected yet.
- The trip list is stored in browser local storage; it is not synced to an account or backend.

## Run locally

Requirements: Node.js compatible with Angular 20 and npm.

```bash
npm install
npm start
```

Then open the local URL printed by Angular CLI (normally `http://localhost:4200`).

Create a production build with:

```bash
npm run build
```

## Main files
- `src/app/app.component.ts` — mock data and interactions.
- `src/app/app.component.html` — homepage composition.
- `src/app/app.component.scss` — component-level layout and styling.
- `src/styles.scss` — global styles and theme tokens.
