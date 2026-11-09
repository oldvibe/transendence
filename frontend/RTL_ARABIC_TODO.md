# RTL and Arabic Support TODO

## Current Gaps

- `src/index.html` hard-codes `<html lang="en">` and does not set a text direction.
- The root app has no language or direction state.
- There is no translation catalog or runtime language switcher.
- The active UI contains English-only labels and descriptions.
- Layout styling needs an RTL audit for physical `left`/`right` positioning, margins, padding, alignment, icons, and directional motion.
- Angular Material components need to receive the active direction through Angular CDK bidi support.
- Date, time, number, and route content are not localized for Arabic.
- Arabic-specific font loading and typography have not been defined.

## TODO

### 1. Language and Direction Foundation

- [ ] Decide supported locale identifiers, at minimum `en` and `ar`.
- [ ] Add a language service or signal-based store for the active locale.
- [ ] Derive direction from locale: English uses `ltr`; Arabic uses `rtl`.
- [ ] Set `document.documentElement.lang` whenever the locale changes.
- [ ] Set `document.documentElement.dir` whenever the locale changes.
- [ ] Persist the selected locale in local storage and restore it on startup.
- [ ] Choose a default locale that matches the product requirements and browser preference policy.
- [ ] Add a language switcher to the navbar with an accessible label and visible current language.
- [ ] Ensure changing language does not reload or lose the current route and user state.

### 2. Translation Content

- [ ] Create translation dictionaries for English and Arabic rather than keeping user-facing strings in templates.
- [ ] Translate navbar links, authentication labels, buttons, headings, empty states, errors, footer text, and accessibility labels.
- [ ] Translate home hero copy, featured-match labels, city descriptions, host-city labels, and navigation actions.
- [ ] Translate match statuses, rounds, team metadata, stadium names, and city names where Arabic naming is required.
- [ ] Define a policy for proper nouns, team names, stadium names, and official tournament terminology.
- [ ] Add pluralization support for match counts, cities, players, and any future statistics.
- [ ] Keep translations complete so Arabic never falls back to missing-key identifiers in production.

### 3. Layout and Styling

- [ ] Add global `direction` handling at the document/app root rather than relying on per-component overrides.
- [ ] Replace physical CSS properties such as `left`, `right`, `margin-left`, and `margin-right` with logical properties where possible.
- [ ] Review Tailwind utilities and add RTL variants or direction-aware classes for asymmetric layouts.
- [ ] Audit hero ordering, text alignment, image overlays, button groups, and arrow icons in RTL.
- [ ] Audit navbar alignment, mobile menu placement, footer columns, cards, grids, and section anchors in RTL.
- [ ] Mirror directional icons such as arrows, chevrons, back/forward controls, and navigation indicators when their meaning is directional.
- [ ] Do not mirror non-directional icons, flags, logos, or imagery that has a meaningful fixed orientation.
- [ ] Check absolute positioning and background-image focal points for Arabic layouts.
- [ ] Preserve readable line lengths and avoid forcing Arabic text into English-oriented `ch` widths.
- [ ] Add Arabic font families with suitable weights and fallback fonts; verify the display font supports Arabic before using it for headings.
- [ ] Recheck line height, truncation, wrapping, button widths, and card heights with Arabic text.
- [ ] Add `scroll-margin` or direction-safe anchor spacing where the fixed navbar affects in-page navigation.

### 4. Angular and Material Integration

- [ ] Add Angular CDK `Directionality` support and update it when the locale changes.
- [ ] Verify Angular Material menus, dialogs, form fields, date pickers, tooltips, and navigation controls in RTL.
- [ ] Ensure overlay containers inherit the active direction.
- [ ] Configure locale data and date/number formatting for Arabic.
- [ ] Decide whether Arabic uses Gregorian dates, a localized Gregorian display, or an additional Hijri representation.
- [ ] Verify keyboard navigation order and focus movement in menus, dialogs, tabs, and forms.

### 5. Data and Formatting

- [ ] Use `Intl.DateTimeFormat('ar', ...)` or Angular locale-aware formatting for match dates and times.
- [ ] Use locale-aware number formatting for scores, rankings, counters, and statistics.
- [ ] Confirm timezone handling for match times and city locations.
- [ ] Translate `Today` and `Tomorrow` and ensure their placement works in RTL.
- [ ] Store machine-readable values separately from translated display labels.
- [ ] Confirm API payloads support Arabic names or define a localized presentation layer for existing IDs.

### 6. Accessibility and Content Quality

- [ ] Keep semantic landmarks and heading order valid in both directions.
- [ ] Add Arabic translations for `alt`, `aria-label`, `aria-current`, status, and navigation text.
- [ ] Verify screen-reader pronunciation and reading order for mixed Arabic/Latin team names and scores.
- [ ] Use appropriate `dir="ltr"` spans for items that must remain LTR, such as URLs, email addresses, codes, and some score/time formats.
- [ ] Test bidirectional text isolation for user-provided names and dynamic content.
- [ ] Recheck color contrast and focus indicators with Arabic glyph shapes and font weights.

### 7. Testing and Verification

- [ ] Add unit tests for locale switching, document `lang`/`dir` updates, persistence, and fallback behavior.
- [ ] Add component tests for translated labels and RTL-sensitive layouts.
- [ ] Test desktop, tablet, and mobile at representative LTR and RTL viewports.
- [ ] Verify no horizontal overflow in Arabic, especially in the hero, match cards, city cards, navbar, and footer.
- [ ] Verify same-page smooth scrolling and anchor placement in both directions.
- [ ] Test keyboard-only navigation and focus order in both locales.
- [ ] Test light, dark, and high-contrast themes with Arabic typography.
- [ ] Add visual regression screenshots for the main routes in English/LTR and Arabic/RTL.
- [ ] Run the Angular build and test suite after localization changes.

## Suggested Implementation Order

1. Establish locale state, document `lang`/`dir`, persistence, and the language switcher.
2. Introduce translation dictionaries and migrate shared layout/home strings.
3. Add Angular Material/CDK directionality and locale-aware formatting.
4. Perform the logical-property and RTL layout audit.
5. Add Arabic font support and tune typography with real Arabic translations.
6. Complete accessibility, visual, responsive, and automated test coverage.
