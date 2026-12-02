# AtlasMatch accessibility: current state and getting started

**Status:** source-code review, 2026-12-02. This is an implementation inventory and
working guide, not a WCAG conformance claim or a substitute for browser and assistive
technology testing.

## What accessibility should cover

Use **WCAG 2.2 Level AA** as the target for all routes and interactions. In practical
terms, AtlasMatch should work for people who:

- navigate with a keyboard, switch device, or voice control rather than a mouse;
- use screen readers, magnification, high contrast, or browser zoom;
- need readable text, clear focus, error recovery, and predictable interactions;
- prefer reduced motion or need layouts that reflow at narrow widths;
- use the supported languages, including Arabic and right-to-left reading order.

Accessibility applies to shared navigation and overlays as much as to each page.
Every route should have meaningful structure and a clear page title, controls with
programmatic names and states, visible focus, and status/error announcements.

## Current state at a glance

### Foundations already present

- The application shell uses header, navigation, main, and footer elements in
  [app.html](../frontend/src/app/app.html).
- Language selection supports English, French, and Arabic. The language service
  updates the document's `lang` and `dir` and persists the locale in
  [language.service.ts](../frontend/src/app/core/services/language.service.ts).
- The navbar has labelled navigation regions, an expanded state on its mobile menu
  button, accessible names for the language/theme controls, and visible-focus styles
  on many links and buttons in
  [navbar.html](../frontend/src/app/core/layout/navbar/navbar.html).
- Shared text fields render labels for ordinary inputs and set `aria-invalid` when
  validation fails in [text-field.html](../frontend/src/app/shared/components/text-field/text-field.html).
  Login, registration, and account forms use this component.
- Some errors, loading/empty states, and toast notifications use `role="alert"`,
  `role="status"`, or live regions. Examples include
  [toast.html](../frontend/src/app/shared/components/toast/toast.html) and
  [error-message.html](../frontend/src/app/shared/components/error-message/error-message.html).
- The modal declares `role="dialog"` and `aria-modal="true"` and closes on Escape or
  backdrop click in [modal.html](../frontend/src/app/shared/components/modal/modal.html)
  and [modal.ts](../frontend/src/app/shared/components/modal/modal.ts).
- Some decorative icons are hidden from assistive technology; city and match cards
  provide image alternatives. Placeholder shimmer and the navigation progress
  indicator have reduced-motion rules in their stylesheets.

### Important gaps to address

- There is no skip-to-content link, and the shell's `<main>` has no stable ID for one
  to target. Route changes do not visibly move keyboard focus to the new page heading.
- Accessibility is inconsistent across the app: several routes are skeletal or have
  no semantic page structure yet (see the route inventory below).
- Dropdown triggers do not expose expanded state or a relationship to their panels.
  The custom dropdown does not show explicit Escape handling, focus placement, or
  focus restoration. The mobile menu button has `aria-expanded`, but no `aria-controls`.
- The modal has dialog semantics but no explicit focus trap, initial focus, focus
  restoration, or labelled-by heading. These need keyboard and screen-reader testing.
- The shared field error text is not connected to its input with `aria-describedby`.
  The checkbox branch of the field component renders no label itself; callers need
  to provide a correctly associated visible label.
- Login replaces its submit label with a visual spinner while submitting; unlike
  registration/account submit controls, it has no explicit busy state or announced
  progress text. Several registration/status strings are hard-coded in English.
- Motion preferences are handled for selected animations only. Global smooth
  scrolling and other transitions/animations are not consistently reduced.
- The theme toggle offers light and dark themes, but no high-contrast mode or user
  text-size control is present. Color contrast has not been independently measured;
  comments in [styles.scss](../frontend/src/styles.scss) are not a verification
  result for all current token combinations and states.
- Some pages have no main landmark or page heading, and some navigation regions are
  unnamed. Dynamic content and errors do not consistently announce or associate
  themselves with the relevant control.
- The repository has no identified automated accessibility test runner or axe/Pa11y
  dependency. Existing Angular tests/builds do not establish accessibility
  conformance.

## Route-by-route inventory and starting points

Routes are declared in [app.routes.ts](../frontend/src/app/app.routes.ts). Start
manual review at the listed URL, then use the keyboard and a screen reader as
described in [Testing checklist](#testing-checklist).

| Area and URL | Current implementation | Accessibility starting point |
|---|---|---|
| Home — `/` | Hero has a labelled heading/section, descriptive visual alternative, and in-page links. The featured-match and city sections currently render empty grids; `home.ts` does not load cards. | Make the empty/loading/data states explicit and announced; verify anchor focus/scroll behavior and heading order. See [home.html](../frontend/src/app/features/home/pages/home/home.html). |
| Matches — `/matches` | Page has a main landmark and heading; match cards are links with an accessible name and flag alternatives; load errors use a shared status component. | Test card names and date/time reading order. Give loading/empty states clear text and announce data changes. See [matches.html](../frontend/src/app/features/matches/pages/matches/matches.html) and [match-card.html](../frontend/src/app/features/matches/components/match-card/match-card.html). |
| Match detail — `/matches/:matchId` | Route exists, but its current `match-detail.html` is empty. | Implement a page landmark, heading, content structure, loading/error states, and accessible names for any controls before considering this route usable. |
| Cities — `/cities` | Main landmark, page heading, and city cards with text and image alternatives. | Test link names (the current card name is “Explore” plus the city name), focus visibility, image alternatives, and narrow-screen reflow. See [cities.html](../frontend/src/app/features/cities/pages/cities/cities.html) and [city-card.html](../frontend/src/app/features/cities/components/city-card/city-card.html). |
| City detail — `/cities/:cityId` | Main/article structure, city heading, stadium heading, and contextual stadium-image alternative. | Verify unavailable/loading states and that the back link and page heading are easy to reach after navigation. See [city-detail.html](../frontend/src/app/features/cities/pages/city-detail/city-detail.html). |
| Trips — `/trips` | Main landmark and heading; empty state is plain text. The template currently has no trip-card markup. | Ensure empty and populated states are distinct and announced; add semantic structure and keyboard-operable controls when trip features are implemented. See [trips.html](../frontend/src/app/features/trips/pages/trips/trips.html). |
| Community — `/community` | The template is a single unlocalized text `div`, without a page heading or landmark. | Add translated content, page heading, landmark, and meaningful loading/empty/error states. See [community.html](../frontend/src/app/features/community/pages/community/community.html). |
| Places — `/explore/places` | Translation placeholder only; no page structure or feature controls yet. | Build and test the complete page before marking it accessible. See [places.html](../frontend/src/app/features/explore/places/pages/places/places.html). |
| Hotels — `/explore/hotels` | Translation placeholder only. | Build and test the complete page before marking it accessible. See [hotels.html](../frontend/src/app/features/explore/hotels/pages/hotels/hotels.html). |
| Restaurants — `/explore/restaurants` | Translation placeholder only. | Build and test the complete page before marking it accessible. See [restaurants.html](../frontend/src/app/features/explore/restaurants/pages/restaurants/restaurants.html). |
| Transport — `/explore/transport` | Translation placeholder only. | Build and test the complete page before marking it accessible. See [transport.html](../frontend/src/app/features/explore/transport/pages/transport/transport.html). |
| Login — `/login` | Authentication labels and field labels are translated; server errors use alert semantics; email autocomplete is set. | Keep an accessible name and announced busy state on the submit button; connect field errors to inputs; test invalid, server-error, and submitting states. See [login.html](../frontend/src/app/features/auth/pages/login/login.html). |
| Register — `/register` | Fields have labels, autocomplete hints, server-error alert, and a busy state. Terms/privacy links are present. | Associate validation text with fields; ensure the terms checkbox has a robust accessible name and associated errors; localize the submitting label; test the complete keyboard form flow. See [register.html](../frontend/src/app/features/auth/pages/register/register.html). |
| Account — `/account` | Profile fields have labels; server errors use alert semantics; security and delete actions open shared modals. | Give section titles heading semantics, verify each modal's focus lifecycle and accessible title, associate field errors, and test destructive-action confirmation without a pointer. See [account.html](../frontend/src/app/features/account/account.html). |
| Account dialogs | Change-email, change-password, and delete-account forms provide field labels; password mismatch is an alert. | The change-email cancel button has no click handler in its template. Verify cancel/close behavior and focus restoration; label the dialog with a visible heading rather than only a fixed English `aria-label`. See [change-email.html](../frontend/src/app/features/account/components/change-email/change-email.html), [change-password.html](../frontend/src/app/features/account/components/change-password/change-password.html), and [delete-account.html](../frontend/src/app/features/account/components/delete-account/delete-account.html). |
| Admin — `/admin` | Route has authentication/role guards, but the page template is only a translated `div`. | Add a page landmark and heading, then review each admin workflow and its permissions/errors when implemented. See [admin.html](../frontend/src/app/features/admin/pages/admin/admin.html). |
| Terms/privacy — `/legal/terms`, `/legal/privacy` | Main landmark, heading, loading/empty status, and error alert. Document text is inserted as HTML. | Test loaded policy heading structure, links, language, and reading order; verify inserted content is trustworthy and semantically structured. See [legal-document.html](../frontend/src/app/features/legal/legal-document/legal-document.html). |
| Session check — `/session-check` | Loading, verification, and failure states have some live/status semantics and retry controls. | Test focus and announcements as the state changes; give the initial full-screen loader a status role/name. See [session-check.html](../frontend/src/app/features/auth/pages/session-check/session-check.html). |
| Forbidden/not found — `/forbidden`, unmatched URLs | Forbidden template has a heading; not-found template has text and a home link but no heading or main landmark. | Add consistent main landmark, clear page heading, and a focusable recovery action. See [forbidden.html](../frontend/src/app/errors/pages/forbidden/forbidden.html) and [not-found.html](../frontend/src/app/errors/pages/not-found/not-found.html). |
| Shared navigation/footer | Header navigation and footer links are shared across routes; responsive mobile navigation and language/theme controls are present. | Test desktop and mobile keyboard operation, menu state announcements, dropdown Escape/focus behavior, current-page indication, and accessible names for each navigation landmark. See [navbar.html](../frontend/src/app/core/layout/navbar/navbar.html) and [footer.html](../frontend/src/app/core/layout/footer/footer.html). |

## Getting the app running

The root [README](../README.md) is the source for full environment setup. The shortest
path is:

1. Start the repository stack with `make` from the repository root.
2. Open `http://localhost:4200`.
3. Use the header language button to switch among English, French, and Arabic; check
   the page in both LTR and RTL. Use the theme button to switch light/dark.
4. Visit the routes in the inventory above. Some routes require seeded data or an
   authenticated user; the home/community/explore/admin/detail pages currently have
   incomplete UI, so treat them as unfinished rather than assuming a missing feature
   is an accessibility failure alone.

For frontend-only development, follow the root README prerequisites and run
`npm install` and `npm start` from `frontend/`. The frontend proxy expects the
backend for API-backed pages. Do not treat a successful build or test run as an
accessibility pass.

## Recommended implementation order

1. **Shared page navigation:** add a visible-on-focus “Skip to main content” link and
   target ID; make every route have a main landmark and one meaningful `h1`; move
   focus to the new route heading on client-side navigation without disrupting normal
   history/back behavior.
2. **Navigation and overlays:** add dropdown `aria-expanded`/`aria-controls`,
   keyboard dismissal, logical focus placement/restoration, and mobile-menu control
   association. Use Angular CDK dialog/focus utilities or equivalent tested behavior
   for modal focus trapping and restoration.
3. **Forms and feedback:** connect each error/help message using stable IDs and
   `aria-describedby`; retain visible labels; make checkbox labels/errors explicit;
   expose busy state and readable progress text; preserve the accessible name while
   buttons are loading.
4. **Finish route UIs:** provide semantic page structure, translated headings,
   understandable loading/empty/error states, keyboard-operable controls, and
   meaningful alternatives for all images/charts for the unfinished areas listed
   above.
5. **Vision and motion:** measure text/control contrast for actual light/dark states,
   hover/focus/disabled/error combinations; add a high-contrast option if required by
   product needs; ensure zoom/reflow and text enlargement; honor
   `prefers-reduced-motion` consistently, including smooth scrolling and loading
   animations.
6. **Language and RTL:** retain the current `lang`/`dir` switching foundation, but
   test translated names and dynamic text, date/time/number presentation, focus and
   reading order, logical layout properties, and Angular Material/CDK overlays in
   Arabic. `frontend/RTL_ARABIC_TODO.md` contains useful RTL topics, but its claims
   that runtime locale switching/translations do not exist are now stale.

## Testing checklist

Run this checklist on each route and on the relevant state variants (loading, empty,
success, validation failure, server failure, and open overlay):

- **Keyboard:** use Tab/Shift+Tab, Enter, Space, and Escape only. Confirm a visible,
  unobscured focus indicator, sensible order, no keyboard trap, working links and
  buttons, and focus returned to the trigger after closing overlays.
- **Screen reader:** check landmarks, one useful page heading, heading order, link
  purpose, button names/states, form labels/errors, loading/error announcements, and
  translated language/direction. Test at least one desktop screen reader and one
  mobile screen reader when supported by the project.
- **Low vision:** zoom to 200% and 400%; check narrow viewport reflow, no clipped
  content or horizontal scrolling for ordinary text, visible focus, and contrast in
  all interactive states. Do not rely on color alone to convey state.
- **Motion:** enable the operating system's reduced-motion preference and verify
  that content remains understandable without decorative movement or smooth-scroll
  effects.
- **Automation:** use the existing Angular checks (`npm test` and `npm run build`
  from `frontend/`) for regressions, and add an accessibility scanner such as axe to
  route/component tests when test infrastructure is chosen. Automated findings
  supplement, rather than replace, keyboard and assistive-technology testing.

Record the route, viewport, browser/assistive technology, tested state, issue, and
result. Re-test shared components across every feature that uses them after fixes.
