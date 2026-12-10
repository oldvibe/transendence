# AtlasMatch redesign — integration plan

**This file is the source of truth for the redesign.** It lists every remaining integration task, in the order work must
happen: shared component library first, then the layout/shell, then the pages, then the cross-cutting cleanup.

Work is only considered finished when the task is ticked **here**, after it has been validated in a browser. Compiling or
matching the prototype is not enough.

- Planning context: `MIGRATION_GUIDE.md` (per-file migration details), `REDESIGN_SUMMARY.md` (what already landed).
- Visual reference: `frontend/designs/design_system/`.
- Token source: `frontend/src/styles.scss` (`--am-*`, `@theme inline`, `am-*` utilities).

---

## 0. How this document is used

### Roles

| Who | Does |
| :--- | :--- |
| User | Picks the tasks to integrate, validates them in a browser (light + dark, EN + AR, 375/768/1024/1440 px), then ticks the box. |
| Agent | Implements only the tasks the user names. Never ticks a box. Never starts an unrequested task. |

### Rules

1. **Nothing is implemented before it is requested.** Naming a page/feature in conversation is a request; an assumption
   that "the next logical piece" should be done is not. If a request is ambiguous or spans several tasks, the agent asks
   which IDs (or proposes a batch and waits for confirmation).
2. **The user owns the checkboxes.** The agent reports "implemented, ready to validate" and stops. A box is only ticked by
   the user, after browser validation. Unticked = not finished, even if the code exists.
3. **No silent scope expansion.** If a task cannot be completed without touching another task, the agent says so and waits,
   or logs it under §6 (discovered work) — it does not fold it into the current task.
4. **One integration = one batch.** A page task (and its declared dependency) is the normal unit. Large pages are split
   into several tasks (list / detail / forms) so they can be requested separately.
5. **Acceptance is visual and behavioral**, per task. Every task's "done when" is the checklist to use in the browser.
6. **Do not renumber tasks.** Finished work keeps its ID; new work is appended with the next free number and noted in §6.

### Status legend

- `[ ]` not started, or implemented but **not validated**
- `[x]` validated by the user in a browser — finished

> Baseline note: the items in §1 have code but are **unvalidated** (no browser was available while building them). They are
> listed as unchecked on purpose.

---

## 1. Baseline — already implemented, awaiting validation

- [ X ] **B-01 — Design tokens & global styles.** Palette (light/dark), Space Grotesk / Inter / Red Hat Mono / Cairo, radii,
  type scale (`am-display-lg`…`am-label-sm`), fixed brand colours.
  Files: `src/styles.scss`, `src/index.html`, `src/app/core/services/theme.service.ts`.
  Check: both themes switch cleanly; body text uses the right family; dark mode does not fall back to light tokens.
- [ X ] **B-02 — Homepage.** Hero, host cities, matchdays, discovery, planner, closing band.
  Files: `features/home/pages/home/*`. Reference: `signature_homepage_beyond_the_game`, `s01_m_signature_homepage_mobile`,
  `r01_homepage_arabic_rtl`.
- [ X ] **B-03 — Core layout: navbar.** Sticky header, crest + wordmark, desktop nav, Explore dropdown, language pill, theme
  toggle, auth states, mobile drawer.
  Files: `core/layout/navbar/**`. Reference: `signature_homepage_beyond_the_game` header, `s31_profile_dropdown_navigation_states`.
- [ X ] **B-04 — Core layout: footer.** Four columns, copyright bar.
  Files: `core/layout/footer/*`.
- [ X ] **B-05 — Shared dropdown, avatar, profile menu, banner, splash recolouring.** Tokens + Material Symbols.
  Files: `shared/components/dropdown/*`, `shared/components/avatar/*`,
  `core/layout/navbar/components/profile-dropdown/*`, `core/layout/auth-layout/{banner,splash}/*`.

---

## 2. Phase A — Shared component library

Build these first; every page in Phase C depends on them. Existing components keep their public API (inputs/outputs/
`ControlValueAccessor`) unless the task says otherwise, so pages can be migrated without logic changes.

- [ x ] **A-01 — Button system.**
  Files: `src/styles.scss` (utility layer), all templates that currently use `.btn`/`.nav-link`.
  Reference: `c01_c22_complete_atlasmatch_component_library`, `auth_component_sheet`, every `s*_d_*` CTA row.
  Work: replace the never-defined `.btn` / `.btn primary` / `.nav-link` classes with one documented set —
  `am-btn`, `am-btn-primary`, `am-btn-secondary`, `am-btn-ghost`, `am-btn-danger`, sizes `am-btn-sm|md|lg`, optional icon slot,
  `min-h-[44px]` (48px for primary form actions), full-width modifier, disabled + loading (`aria-busy`) states, RTL-safe
  icon spacing. Remove `.btn` from existing templates so no undefined class survives.
  Done when: every variant renders in both themes at 44/48px, focus ring is visible, disabled and loading look distinct,
  icons flip correctly in `ar`, and no template references `.btn`, `.btn primary`, `.nav-link`.

- [ x ] **A-02 — Text field.**
  Files: `shared/components/text-field/*`.
  Reference: `auth_component_sheet`, `s18_create_trip_form_desktop`, `s26/s27/s28` state sheets, `validation_server_error_loading_states`.
  Work: restyle the existing `ControlValueAccessor` field: label (`am-label-sm`), 48px input, `surface-container-lowest`,
  `outline-variant` border, focus ring in `primary`, error border + `am-body-sm` message, hint text, optional leading/trailing
  icon, textarea variant, disabled state. Keep `label`, `type`, `autocomplete`, `errorMessages`, `blur`, `ariaInvalid`,
  `ariaDescribedBy`, `inputId`.
  Done when: valid/invalid/touched/disabled render correctly in both themes and RTL; label is associated via `for`/`id`;
  error text is announced (`aria-describedby`); existing auth/account forms still submit.

- [ x ] **A-03 — Select & date input.**
  Files: new `shared/components/select/*` (or an extension of `text-field`), usages in trip forms.
  Reference: `s18/s19/s20` (city, match, transport selects), `s21` (date/time pickers).
  Work: native-select wrapper matching A-02 metrics (keyboard + mobile friendly), plus a date/time input consistent with it.
  No custom popup listbox unless the native control cannot meet the design.
  Done when: keyboard-only use works, options are readable in dark mode, RTL chevron flips, forms keep their current values API.

- [ x ] **A-04 — Checkbox, radio, toggle.**
  Files: new primitives in `shared/components/` (or `styles.scss` + a thin directive).
  Reference: `auth_component_sheet`, `s24_d_account_profile_desktop` (notification toggles), `s35/s36` legal consent.
  Work: one style per control with 44px hit area, token colours, focus ring, disabled and error states.
  Done when: accessible name comes from the label, `:focus-visible` visible on dark and light, toggles animate without layout shift.

- [ x ] **A-05 — Avatar (validate + complete).**
  Files: `shared/components/avatar/*`.
  Reference: `s31_profile_dropdown_navigation_states`, `s24/s25`.
  Work: verify current token styling; add documented sizes (24/32/36/48/96), initials fallback with deterministic colour,
  optional status dot, image-error fallback.
  Done when: broken image URL falls back to initials, sizes match the design, no `--atlas-*` fallback remains.

- [ x ] **A-06 — Dropdown menu (validate + complete).**
  Files: `shared/components/dropdown/*`.
  Reference: `s31`, prototype Explore menus.
  Work: verify token styling; add optional item description, danger item, separators/section labels, disabled item, and a
  checked/selected state; ensure overlay positioning follows text direction.
  Done when: opens/closes with mouse, Enter/Space and Escape; focus returns to the trigger; panel stays inside the viewport on
  mobile; panel is readable in both themes and positioned on the correct side in RTL.

- [ x ] **A-07 — Modal / dialog shell.**
  Files: `shared/components/modal/*`.
  Reference: `s22_delete_trip_confirmation_desktop`, `s29_delete_account_desktop`, `s25_profile_photo_upload_states`.
  Work: restyle the CDK overlay shell: `surface-container-lowest`, `rounded-xl`, `outline-variant` border, max-width steps,
  padding, title/description/actions slots, close button, backdrop with blur; mobile presentation as a bottom sheet where the
  design calls for it.
  Done when: Escape and backdrop click close it, focus is trapped and restored, body scroll is locked, layout works at 375 px
  and 1440 px, RTL mirrors correctly.

- [ x ] **A-08 — Confirm dialogue.**
  Files: `shared/components/confirm-dialogue/*`.
  Reference: `s22/s23`, `s29/s30`.
  Work: restyle on top of A-07/A-01/A-02; keep `DialogueConfig` (`prompt`, `typed`, `cancel`, `confirm`) and the typed
  confirmation gate exactly as-is.
  Done when: destructive variant is visually distinct, typed confirmation enables the button only on exact match, cancel
  returns `false` and confirm `true` (existing callers unchanged), keyboard-only path works.

- [ x ] **A-09 — Toast / notifications.**
  Files: `shared/components/toast/*`, `styles.scss` if needed.
  Reference: `validation_server_error_loading_states`, `s25` upload states.
  Work: restyle to `surface-container-lowest` card with semantic icon/accent per severity (success/error/info), 44px dismiss
  target, max width, stacking; Material Symbols instead of `mat-icon`.
  Done when: all three severities read correctly in both themes, toasts do not cover the sticky header CTAs, dismiss works by
  keyboard, RTL text aligns correctly.

- [ x ] **A-10 — Error message / retry panel.**
  Files: `shared/components/error-message/*`.
  Reference: `s37/s38_system_error_pages_*`, `s04` "STATE 4: ERROR & RETRY".
  Work: `error-container` panel, icon, `am-headline-sm` title, description, `Retry` button with `refresh` icon; keep inputs
  `errorMessageTitle`, `errorMessageDescription`, `retry`, `retryFn` (used by the matches page).
  Done when: retry fires once per click, panel is centered in its container, readable in dark mode, works with long French
  and Arabic copy.

- [ x ] **A-11 — Empty message.**
  Files: `shared/components/empty-message/*` (and delete the stray `empty-message/.ts` file in the same task).
  Reference: `s16_my_trips_list_*` empty state, `s04` "STATE 3: EMPTY".
  Work: icon/illustration slot, title, description, optional CTA; keep the current input contract.
  Done when: renders centered at both breakpoints, CTA is reachable by keyboard, both themes correct.

- [ x ] **A-12 — Placeholder / skeleton.**
  Files: `shared/components/placeholder/*`.
  Reference: `s04` "STATE 2: LOADING SKELETON", `s15` catalog loading.
  Work: keep the `className` input; skeleton blocks in the shape of the consuming card, subtle pulse that respects
  `prefers-reduced-motion`.
  Done when: no layout jump when real content replaces the skeleton, animation stops under reduced motion, dark-mode contrast ok.

- [ x ] **A-13 — Badge / chip / status pill.**
  Files: new `shared/components/badge/*`.
  Reference: match status pills in `s06`, category chips in `s08/s10/s12/s14`, `s01` host-city chips.
  Work: variants (neutral / success / warning / danger / brand), sizes, optional leading dot or icon, filter-chip mode
  (toggleable, `aria-pressed`).
  Done when: all variants pass contrast in both themes, chip mode reports pressed state, wrapping does not break layout in `ar`.

- [ x ] **A-14 — Language switcher & theme toggle.**
  Files: new `shared/components/language-switcher/*`, `shared/components/theme-toggle/*`, replace the inline blocks in
  `navbar.html`, reuse in the auth layout header.
  Reference: header controls in `signature_homepage…`, `login_arabic_rtl`, `s24`.
  Work: extract the EN/FR/AR segmented pill and the `contrast` button from the navbar into shared components, keeping
  `language.setLocale()` and `theme.toggle()`; `aria-pressed`, `aria-label` from i18n.
  Done when: both controls behave identically in navbar and auth header, pressed state is exposed, switching language does not
  close a menu or lose focus, RTL flips the order.

- [ x ] **A-15 — Context prompt (`ctx-prompt`).**
  Files: `shared/components/ctx-prompt/*`.
  Reference: `s31_profile_dropdown_navigation_states`.
  Work: restyle to tokens; confirm it is still used, otherwise schedule removal in D-01.
  Done when: renders correctly where it is used (list the call sites in the task report) or is confirmed dead.

- [ x ] **A-16 — Google auth button.**
  Files: `features/auth/components/google-auth-button/*`.
  Reference: `login_desktop` / `register_desktop` "Continue with Google".
  Work: secondary-button spec (`min-h-[48px]`, `rounded-md`, `surface-container-lowest`, `border-outline-variant`, Google
  4-colour SVG). Keep `GoogleIdentityService` untouched.
  Done when: looks right in both themes, click still starts the real identity flow, keyboard focus visible.

---

## 3. Phase B — Layout & shell

- [  x ] **B-06 — Auth layout.**
  Files: `core/layout/auth-layout/auth-layout.{ts,html,scss}`, `auth-layout.global.scss`.
  Reference: `login_desktop`, `register_desktop`, `login_mobile`, `register_mobile`, `login_arabic_rtl`, `r06_create_account_arabic_rtl`.
  Work: 50/50 split — left column `px-6 py-8 sm:px-12 lg:px-16 xl:px-24` with header (logo, A-14 controls), `max-w-md`
  centred `<router-outlet>` area and legal footer; right column `hidden lg:block p-4` framed `rounded-xl` stadium image with
  gradient and zellige pattern, `display-lg` editorial line in `on-primary`-safe colours. Keep `<app-auth-gate>` wrapping
  the outlet.
  Done when: form column is centred at every breakpoint, image column disappears below `lg` with no gap, Arabic mirrors to
  RTL, dark theme keeps the image frame dark-on-surface, keyboard order is header → form → legal links.

- [ x ] **B-07 — Splash / loading session.**
  Files: `core/layout/auth-layout/splash/*`.
  Reference: `s39_session_check_guard_states_desktop` "Loading session".
  Work: brand-crest spinner, `role="status"`, accessible label, token colours.
  Done when: covers the viewport without scroll, announces once, respects reduced motion.

- [ x ] **B-08 — Session-check states + retire banner/navigation-bar.**
  Files: `features/auth/pages/session-check/*`, `core/layout/auth-layout/banner/*`, `core/layout/navigation-bar/*`, `app.html`, `app.ts`.
  Reference: `s39/s40`.
  Work: present unverified/failed session as a card with retry inside `session-check`; remove `app-banner` and
  `app-navigation-bar` from the shell; delete the two folders and their bindings once removed.
  Done when: unverified session shows the card and retry works, no global progress bar or sticky banner appears, no import
  references the deleted folders.

- [ x ] **B-09 — Shell finalisation.**
  Files: `app.html`, `app.ts`, `app.scss`.
  Reference: `design_system/*_d_*` shells, `s37/s38`.
  Work: route the `down` ("shut down by authorities") branch through the error page + i18n key instead of hard-coded
  English; add skip-link/main landmark; ensure `<main>` grows and the footer sits at the bottom on short pages; keep
  `[dir]="language.dir()"`.
  Done when: `down = true` renders a translated, styled state; skip-link appears on first Tab; short pages do not leave a
  white gap above the footer; RTL attribute still applied.

- [ x ] **B-10 — Header/footer responsive + RTL re-validation.**
  Files: navbar/footer (no new work expected; validation of B-03/B-04 + A-14).
  Done when: at 375 px only burger + Create account + avatar show; at 1024 px the desktop nav replaces the drawer with no
  flicker; nav is reachable by keyboard end-to-end; `ar` mirrors padding and the drawer's active row.

---

## 4. Phase C — Pages

Order inside the phase is the recommended integration order (highest-traffic first). Each page task covers its own
desktop, mobile and Arabic reference folders.

### Auth

- [ x ] **C-01 — Login page.**
  Files: `features/auth/pages/login/*`. Reference: `login_desktop`, `login_mobile`, `login_arabic_rtl`, `auth_component_sheet`.
  Work: A-02 fields, A-01 buttons, A-16 Google button, A-10 for server errors, keep every form control, validator and
  redirect behaviour.
  Done when: validation, server error, loading and success paths all look per the state sheets; password toggle works;
  submit disabled state correct; RTL layout correct.
- [ x ] **C-02 — Register page.**
  Files: `features/auth/pages/register/*`. Reference: `register_desktop`, `register_mobile`, `r06_create_account_arabic_rtl`.
  Work: same component language as C-01; multi-field layout, consent checkbox (A-04), password rules/hints.
  Done when: field-level and form-level errors show in the new styling, consent is required, no horizontal scroll at 375 px,
  Arabic mirrors.
- [ ] **C-03 — Auth gate / already-signed-in.**
  Files: `features/auth/pages/auth-gate.ts`, `already-signed-in.ts`. Reference: `s39/s40`.
  Work: styled holding state, no flash of unstyled form.
  Done when: no layout flash on guarded routes, redirect states are readable.

### Cities

- [ x ] **C-04 — Cities directory.**
  Files: `features/cities/pages/cities/*`, `features/cities/components/city-card/*`, `cities.service.ts` (read only).
  Reference: `s04_d_cities_directory_desktop`, `s04_m_cities_directory_mobile`, `r02_host_cities_directory_arabic_rtl`.
  Work: header band, search/filter row (A-02/A-13), responsive card grid (A-14 card styling), loading (A-12), empty (A-11),
  error (A-10) states.
  Done when: grid matches 3/2/1 columns, filters persist in the URL or state as they do today, all three states render, RTL
  grid and card text mirror.
- [ x ] **C-05 — City detail.**
  Files: `features/cities/pages/city-detail/*`. Reference: `s05_d_city_experience_desktop`, `s05_m_city_experience_mobile`.
  Work: hero, overview, POI/stadium sections, related cards.
  Done when: unknown slug shows the error state, long descriptions do not break layout, mobile hero stacks correctly.

### Matches

- [ x ] **C-06 — Match center (list).**
  Files: `features/matches/pages/matches/*`, `components/match-card/*`.
  Reference: `s06_d_match_center_desktop`, `s06_m_match_center_mobile`, `r03_match_center_arabic_rtl`.
  Work: day/competition filters, match cards (score, status pills A-13, team crests), loading/empty/error via A-10–A-12.
  Done when: cards show all states (scheduled/live/finished), filters work, retry from A-10 refetches, mobile stacks,
  Arabic numbers/dates read correctly.
- [ x ] **C-07 — Match detail.**
  Files: `features/matches/pages/match-detail/*`. Reference: `s07_d_match_experience_desktop`, `s07_m_match_experience_mobile`.
  Work: scoreboard header, teams/players, related city/venue links.
  Done when: missing data (no lineup, no score yet) renders placeholder content not layout breaks; mobile sticky header does
  not hide content.

### Catalog / directories

- [ ] **C-08 — Unified catalog (hotels, places, transport).**
  Files: `features/catalog/*`, `features/explore/{hotels,places,transport}/*`.
  Reference: `s15_unified_catalog`, `s10_hotels_directory`, `s12_places_directory`, `s14_transport_directory`.
  Work: one catalog template driven by `data.category`, category chips (A-13), cards, filters, all states.
  Done when: all three routes render through the same template with correct headings/filters, category switch keeps
  scroll/filter state, chips show active state, mobile grid correct.
- [ ] **C-09 — Restaurants directory.**
  Files: `features/restaurants/*`. Reference: `s08_restaurants_directory`.
  Work: directory layout, cards, filters, states.
  Done when: parity with C-08 patterns, no duplicated one-off styles, RTL check.
- [ ] **C-10 — Entity detail concepts (hotel / place / restaurant).**
  Files: new detail views or route-driven sections. Reference: `s09_restaurant_detail_concept`,
  `s11_hotel_detail_concept`, `s13_place_detail_concept`.
  Work: **design decision required** — these are concepts; confirm scope (single reusable detail page vs three pages)
  before starting. No routes exist for them today.
  Done when: scope confirmed in §6 and the chosen implementation passes the same states/breakpoints/RTL checks as C-05.

### Trips

- [ x ] **C-11 — My trips list.**
  Files: `features/trips/pages/trips/*` (single component, ~27-line template today), `trips.service.ts` (a stub, unused by
  the page — leave it alone).
  Reference: `s16_d_my_trips_list_desktop`, `s16_m_my_trips_list_mobile`, `r04_my_trips_list_arabic_rtl`.
  Work: trip cards with date range/item count, pagination, create entry point, loading/empty/error states (A-10–A-12).
  Done when: pagination works, empty state CTA opens the create form, selecting a trip still opens its detail, all states
  render in both themes.
- [ x ] **C-12 — Trip detail & itinerary.**
  Files: `features/trips/pages/trips/*`, `app-routes.ts` (`ROUTE_PATTERNS.trips` is the only trips route — there is **no**
  `trips/:tripId`). Reference: `s17_d_trip_detail_itinerary_desktop`, `s17_m_trip_detail_itinerary_mobile`.
  Work: restyle the existing inline `selected()` detail — header, day-grouped timeline, item rows with move/remove actions,
  desktop list+detail split and mobile presentation. **Design decision required** (§6 #6) before adding a route.
  Done when: scope confirmed in §6, day grouping matches the real `days[]` payload, empty day renders something sane,
  move/remove still call the existing PATCH/DELETE endpoints, timeline readable in dark mode and mirrored in RTL.
- [ x ] **C-13 — Create / edit trip form.**
  Files: `features/trips/pages/trips/*` (existing `create()`, `updateTrip()`). Reference: `s18_create_trip_form_desktop`,
  `s19_create_trip_form_mobile`, `s20_edit_trip_form_desktop`.
  Work: A-02/A-03 fields for title, city (paginated `/api/v1/cities`), start/end dates, validation summary; same fields for
  the edit panel. Keep the existing validation rules (required fields, `endDate >= startDate`).
  Done when: invalid submit shows field + summary errors instead of a generic error flag, create and edit share the field
  components, mobile form has no horizontal scroll, RTL date layout correct.
- [ x ] **C-14 — Add itinerary item + delete confirmation.**
  Files: `features/trips/pages/trips/*` (`addNote`, `addCatalogItem`, paginated `loadChoices`, `deleteTrip`), A-08.
  Reference: `s21_add_itinerary_item_form_desktop`, `s22_delete_trip_confirmation_desktop`, `s23_delete_trip_confirmation_mobile`.
  Work: item form (type NOTE/MATCH/HOTEL/RESTAURANT/PLACE, date, time, note, paginated catalog choices) styled with
  A-02/A-03; replace the `window.confirm` in `deleteTrip()` with the A-08 dialogue so the confirmation text is translated
  and themeable.
  Done when: all five item types can be added, choice paging works, no `window.confirm` remains, both flows complete by
  keyboard only, cancel leaves data untouched.

### Account

- [ ] **C-15 — Account profile.**
  Files: `features/account/account.*`. Reference: `s24_d_account_profile_desktop`, `s24_m_account_profile_mobile`,
  `r05_account_profile_arabic_rtl`.
  Work: section nav, profile summary, preferences (A-04), A-14 controls.
  Done when: all sections reachable on mobile (tabs or accordion), unsaved-changes `canDeactivate` still active, RTL order.
- [ ] **C-16 — Profile photo upload.**
  Files: `features/account/account.{html,ts}` (the avatar upload block: `avatarPreview`, `avatarBusy`, `uploadAvatar()`; there
  is no separate component). Reference: `s25_profile_photo_upload_states`.
  Work: upload/drag states, preview, progress, error via A-09.
  Done when: each state from the sheet is reproducible with a real file, oversized/wrong-type errors readable, keyboard
  alternative to drag-and-drop.
- [ ] **C-17 — Change email.**
  Files: `features/account/components/change-email/*`. Reference: `s26_change_email_states`.
  Work: field states, verification feedback, error mapping.
  Done when: all success/pending/error states from the sheet render, current email is displayed, no visual regression in form
  styles shared with C-18.
- [ ] **C-18 — Change password.**
  Files: `features/account/components/change-password/*`. Reference: `s27_change_password_states`.
  Work: current/new/confirm fields, strength rules, error mapping.
  Done when: rule list updates live, mismatch error associates to the right field, success toast uses A-09.
- [ ] **C-19 — Two-factor authentication.**
  Files: `features/account/components/two-factor-settings/*`. Reference: `s28_two_factor_authentication_2fa`.
  Work: enable/disable flow, QR code panel, recovery codes, confirm-code field.
  Done when: QR renders at a scannable size, code field accepts paste, disable flow asks for confirmation, dark mode legible.
- [ ] **C-20 — Delete account.**
  Files: `features/account/components/delete-account/*`. Reference: `s29_delete_account_desktop`, `s30_delete_account_mobile`.
  Work: warning panel, destructive confirmation (A-08), typed confirmation.
  Done when: action is impossible without confirmation, cancel is the default focus, mobile sheet layout works.

### Community / legal / admin

- [ ] **C-21 — Community hub.**
  Files: `features/community/*`. Reference: `s33_community_hub_concept`, `s34_matchday_fan_chat_concept`.
  Work: **design decision required** — hub only, or hub + chat? Confirm scope in §6 first.
  Done when: confirmed scope renders with all states and passes the standard checks.
- [ ] **C-22 — Legal documents (terms, privacy).**
  Files: `features/legal/legal-document/*`. Reference: `s35_terms_of_service`, `s36_privacy_policy`.
  Work: long-form typography (`am-body-lg`, headings, lists, tables of contents), effective-date block.
  Done when: long text is readable at 375 px (measure ≤ ~72ch), headings have anchors, RTL prose aligns right, both themes.
- [ ] **C-23 — Admin console.**
  Files: `features/admin/pages/admin/*`. Reference: `s32_admin_console_concept`.
  Work: **design decision required** — concept only; confirm the retained panels before styling.
  Done when: confirmed scope renders, tables scroll horizontally on mobile, destructive actions use A-08.

### Errors

- [ ] **C-24 — Not found & forbidden.**
  Files: `errors/pages/not-found/*`, `errors/pages/forbidden/*`.
  Reference: `404_offside_desktop_light`, `404_offside_desktop_dark`, `404_offside_mobile_light`,
  `404_offside_mobile_dark`, `404_offside_arabic_rtl`, `404_experimental_route_concept`.
  Work: full-page composition, crest, "Back home" primary action, correct status semantics.
  Done when: both routes render the new page in both themes, Arabic mirrors, primary action returns to `/`.

---

## 5. Phase D — Cross-cutting cleanup (after pages)

- [ ] **D-01 — Purge dead tokens and files.** `--atlas-*` references down to zero (`grep -r -- '--atlas-' src/app`), delete
  `auth-layout.global.scss` (empty `.session-banner`), `session-banner.ts` (no template), `empty-message/.ts`,
  `navigation-bar/`, `banner/`, unused Sass partials, `.btn`/`.nav-link` definitions, `nav-md:` if any remain.
  Done when: grep returns nothing, build passes, no visual change.
- [ ] **D-02 — i18n parity.** Every new key present in `en`, `fr`, `ar`; decide `dar` (exists on disk, absent from
  `availableLangs`); no hard-coded strings in templates (including the `down` branch and page titles such as `/trips`,
  `/catalog`).
  Done when: switching language shows no key names, French/Arabic text does not overflow buttons or cards.
- [ ] **D-03 — RTL audit.** All routes in `ar`: logical properties, icon mirroring, `dir`-aware overlays, numbers/dates.
  Done when: no clipped or reversed layouts across the audited pages; documented exceptions.
- [ ] **D-04 — Dark-mode audit.** Every route in dark: contrast of text on surfaces, images, charts, overlays, focus rings.
  Done when: no light-on-light or dark-on-dark region; screenshots of each page recorded in the task report.
- [ ] **D-05 — Accessibility audit.** Landmarks, skip-link, headings order, labels, focus visibility, `aria-*` on custom
  controls (A-06/A-07/A-13), reduced motion, 200% zoom.
  Done when: keyboard-only pass completes every main flow; axe (or equivalent) has no serious issues on the audited pages.
- [ ] **D-06 — Responsive audit.** 375 / 768 / 1024 / 1440 / 1920 px on every route.
  Done when: no horizontal scroll, sticky header does not cover anchors, footer sticks to the bottom on short pages.

---

## 6. Decisions & discovered work

Use this section to record scope decisions and anything found during a task that belongs to another task. The agent appends
here instead of silently expanding scope; the user resolves decisions.

| # | Type | Note | Status |
| :--- | :--- | :--- | :--- |
| 1 | Decision | Entity detail pages (`s09`, `s11`, `s13`) are concepts with no routes — one reusable detail page or three pages? Blocks C-10. | open |
| 2 | Decision | Community scope: hub only (`s33`) or hub + matchday chat (`s34`)? Blocks C-21. | open |
| 3 | Decision | Admin console (`s32`) is a concept — which panels are in scope? Blocks C-23. | open |
| 4 | Decision | Keep or drop the `dar` locale file (not in `availableLangs`). Blocks D-02. | open |
| 5 | Decision | Header "My Trips" link is visible for guests; keep (redirects to login) or show only when authenticated? | open |
| 6 | Decision | No `trips/:tripId` route exists and `features/trips` has one 27-line component holding list + detail + forms; does the itinerary get its own route (`s17`) or stay in the list page? Blocks C-12. | open |
| 7 | Decision | Phase A primitives (A-02/A-03/A-04/A-13) have no page consuming them yet, so they cannot be checked in a browser. Add a temporary dev-only gallery route (e.g. `/design-system`) to validate the component library, or validate each one only after its first page lands? | open |
| 8 | Discovered | `[className]` was passed to `app-text-field` from login, register, account, change-email, change-password, delete-account, two-factor, matches and confirm-dialogue with pre-redesign `--atlas-*` utilities (`--atlas-input-bg`, `--border`, … are defined nowhere), so the input rendered with an invalid background and border. Bindings and the now-redundant host `space-y-*` removed in the shared-component pass; field chrome, `label-md` labels and the 2px error edge now come from `.am-field__*` only. | resolved |
| 9 | Discovered | `city-detail.html` still uses an undefined `.secondary` class on its location actions. Fold into C-05. | recorded |
| 10 | Discovered | `grid-placeholder.html` still passes `bg-[var(--atlas-surface)]` to `app-placeholder`; A-12 now provides the token surface on `.placeholder`, so the call-site class should be dropped in C-04. | recorded |
| 11 | Discovered | `form-styles.scss` no longer draws a card around the change-email / change-password / delete-account forms because A-07's modal shell is now the card; those forms' headings and muted copy still use undefined `--atlas-text`/`--atlas-muted` until C-17/C-18/C-20. | recorded |
| 12 | Discovered | `ar.json` has no `defaults` subtree at all (confirm-dialogue cancel/confirm fall back); only `defaults.close` was added for A-07. Complete the Arabic keys in D-02. | recorded |
| 13 | Discovered | A-14 is ticked, but `shared/components/language-switcher/*` and `shared/components/theme-toggle/*` do not exist and the navbar still inlines its language menu + `contrast` button. B-06 kept the old single-wordmark auth shell (design's EN/FR/AR pill and legal footer dropped — they duplicated the global shell), so the auth header still has no language/theme controls; extract both when A-14 is actually done. | recorded |
| 14 | Discovered | Auth routes still render inside the global shell (`app.html`: `app-navbar` above, `app-footer` below), so the new auth layout sits between the site header and footer even though `login_desktop` shows neither. Belongs to B-08/B-09 shell work; B-06 only sizes itself to the 5rem navbar. | recorded |
| 15 | Discovered | `sessionCheck.currentSessionUnverified` was only rendered by the retired `app-banner`, so it is now an unused key in `en`/`fr`/`ar`. Drop or repurpose during D-02 i18n parity. | recorded |

---

## 7. Recommended batches

Request these as units; each ends with a browser checklist for the user.

1. **Batch 1 — component foundations:** A-01, A-02, A-03, A-04, A-13.
2. **Batch 2 — overlays & feedback:** A-07, A-08, A-09, A-10, A-11, A-12.
3. **Batch 3 — component polish/validation:** A-05, A-06, A-14, A-15, A-16.
4. **Batch 4 — auth shell & pages:** B-06, B-07, B-08, B-09 then C-01, C-02, C-03.
5. **Batch 5 — directories:** C-04, C-05, C-06, C-07, C-08, C-09.
6. **Batch 6 — trips:** C-11 → C-14.
7. **Batch 7 — account:** C-15 → C-20.
8. **Batch 8 — remaining pages:** C-21 → C-24 (after §6 decisions).
9. **Batch 9 — audits & cleanup:** D-01 → D-06.

---

## 8. Task template (append new work here, next free ID)

```md
- [ ] **X-00 — Title.**
  Files: `path/*`. Reference: `design_system/folder`.
  Work: what changes, which shared components are used, what must not change.
  Done when: concrete, browser-checkable statements (theme, RTL, breakpoints, keyboard, existing behaviour preserved).
```
