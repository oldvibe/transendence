# AtlasMatch redesign — implementation summary

Scope of this work: migrate the **homepage** and the **core layout (app shell: navbar + footer)** of the Angular app to the
design-system look defined in `frontend/designs/design_system`. Other feature pages still use the old `--atlas-*` styling and
are untouched (apart from a few shared components listed below).

Reference material: `frontend/MIGRATION_GUIDE.md` (migration plan) and
`frontend/designs/design_system/signature_homepage_beyond_the_game/code.html` (homepage prototype).

---

## 1. Design decisions taken up front

| Decision | Rationale |
| :--- | :--- |
| `design_system/` is the canonical visual source, not `auth_system/` | `design_system` (Space Grotesk / Inter, primary `#366B0B` light / `#3DD68C` dark, backgrounds `#F7F5EF` / `#040511`) appears in every current screen; `auth_system` (Playfair / Alata, `#006E05` / `#4BE340`) only in the auth prototypes. |
| Token layer (`--am-*`) updated globally instead of scoped to the homepage | The homepage and the shell cannot be built without the type scale, radii and palette. This is the one change that intentionally reaches beyond the homepage: auth pages and anything else using `--am-*` inherit the new values. |
| `frontend/designs` used as the prototype root | `frontend/new-design` does not exist. |
| Typography utilities are mobile-first responsive (`.am-display-lg`, `.am-headline-lg`) | Tailwind emits `lg:` utilities *before* the custom `@utility` rules (verified by byte offsets in the compiled CSS), so `class="am-display-lg lg:text-[56px]"` would have lost the cascade. Baking the breakpoints into the utility avoids the ordering trap. |
| On-image CTAs use the fixed dark-theme primary (`bg-[#3dd68c] text-[#042917]`) | The light-theme primary (`#366B0B`) is too dark against the hero photo and the forest band; the bright green reads in both themes. |
| Homepage content is static, typed data in the component | No cities/matches service wiring yet; the markup is ready for it (arrays of typed objects). |
| Imagery generated locally | Prototype images are non-production `lh3.googleusercontent.com/aida/...` URLs. |

---

## 2. Design tokens, fonts, global styles

`src/styles.scss`

- Palette re-derived for both themes (`--am-primary`, `--am-on-primary`, `--am-primary-container`,
  `--am-secondary*`, `--am-surface*`, `--am-outline*`, `--am-error*`), including new
  `--am-surface-dim` and `--am-surface-bright`.
- Fixed brand colours exposed to Tailwind: `stadium-midnight #040511`, `atlas-forest #102D24`, `warm-ivory #F7F5EF`,
  `sandstone #D8C7A8`, `moroccan-crimson`, `brand-green`.
- Fonts: Space Grotesk (display), Inter (body), Red Hat Mono (mono), Cairo for Arabic.
- Radii: `6 / 10 / 12 / 16 / 24`.
- Type scale rewritten: added `am-headline-sm`, `am-title-md`, `am-body-sm`; removed `am-headline-md`, `am-title-lg`;
  `am-label-lg` (15/600), `am-label-sm` (12/700/0.8, uppercase), `am-mono-sm` (12/500).
- `.am-wordmark` switched to Space Grotesk.
- Material 3 bridge and `@theme inline` mapping kept in sync with the new names.

`src/index.html`

- Added Space Grotesk, Inter, Red Hat Mono and Material Symbols Outlined. Roboto / Material Icons retained because
  un-migrated components still use `<mat-icon>`.

`src/app/core/services/theme.service.ts`

- `apply()` now sets `data-theme` for **both** themes and toggles `.dark`, so the `dark:` variant and the `[data-theme]`
  token block stay in agreement (dark mode previously left the token block stale).

---

## 3. Homepage

`src/app/features/home/pages/home/` — `home.ts`, `home.html`, `home.scss`

Six sections, all static data typed in the component (`HomeLink`, `FeaturedCity`, `DiscoverCard`, `ItineraryItem`;
arrays `hostCities`, `featuredCities`, `matchdays`, `discovery`, `itinerary`, `routes = APP_ROUTES`):

1. **Hero** — full-bleed stadium photo, `min-h-[640px]`, gradient scrim, `display-lg` headline, primary + ghost CTAs,
   host-city strip.
2. **Host cities** — 12-column grid, 7/5 split, image tiles with overlaid labels.
3. **Matchdays** — `surface-container-low` band, three match cards (`md:grid-cols-3`).
4. **Discovery** — editorial card grid over `surface`, mint-tea image feature.
5. **Planner** — numbered itinerary steps.
6. **Closing band** — `atlas-forest` panel with the final CTA.

Component-scoped SCSS is thin: `:host`, an image drag guard, and Material Symbols variation settings.

Images added under `public/assets/images/`:

- `cities/casablanca.jpg`, `cities/tangier.jpg`, `cities/marrakech.jpg` (derived from `koutoubia.jpg`)
- `discovery-mint-tea.jpg`
- hero reuses the existing `hero/stadium-molay-abdellah.jpg`

---

## 4. Core layout (app shell)

### Navbar — `core/layout/navbar/navbar.{ts,html,scss}`

- Sticky header, `h-20`, `max-w-[1440px] px-6 lg:px-12`, `bg-surface/95` with backdrop blur,
  `border-b border-outline-variant`.
- Brand: inline SVG crest (forest/midnight tile, ivory star, crimson dot) + Space Grotesk wordmark.
- Desktop nav (`lg+`): Home, Cities, Matches, Explore (dropdown), My Trips, Community, with the
  active-item underline (`border-primary`, `text-primary`).
- Explore panel keeps the existing `app-dropdown` component and its keyboard/ARIA contract
  (`aria-haspopup`, `aria-expanded`, `aria-controls`, roving focus) instead of the prototype's static markup.
- Right cluster: EN/FR/AR segmented pill (`aria-pressed`), single round `contrast` theme toggle, then auth state —
  `Log in` text link + green `Create account` button when signed out, avatar + `profile-dropdown` when signed in,
  `primary-container` badge when unverified.
- Breakpoint changed from `1286px` to **1024px** so the CSS `lg:` classes and the `isDesktop()` collapse logic agree;
  the dead `nav-md:` variant usage is gone.
- Mobile drawer: `surface-container-lowest`, 48px rows, `rounded-lg`, `aria-expanded` on the toggle.
- Material `MatMenu`/`MatIcon`/`MatButton` usage removed from the navbar in favour of Material Symbols; the development
  build's initial total is 2.80 MB raw (2.68 MB `main.js` + 119 kB `styles.css`).
- Nav model gained `nav.links.home`; My Trips points at `nav.account.trips`.

### Footer — `core/layout/footer/footer.{ts,html}`

- Replaced the old 2-column brand + inline links with the design's four-column footer
  (`grid-cols-1 md:grid-cols-4 gap-8 py-12`, `surface-container-low`, `border-t`):
  brand + tagline, **Explore** (cities, matches, hotels, restaurants, places, transport),
  **Account** (trips, log in, create account), **Legal** (terms, privacy, GitHub).
- `copyrightYear` / `copyrightHolder` and Transloco usage preserved; copyright bar kept.

### Supporting shell changes

- `shared/components/dropdown/dropdown.scss` no longer references the undefined `--atlas-*` variables: panel is now
  `surface-container-lowest`, `rounded-lg`, `outline-variant` border, token shadow, 44px rows, token focus ring;
  the broken `font-size: 0.5rem` and the RTL-hostile `translateX` hover were removed.
- `dropdown.html` and `profile-dropdown.html` restyled to tokens + Material Symbols.
- `shared/components/avatar/avatar.scss` moved from `--atlas-*` fallbacks to `--am-*` (dark-mode safe).
- `app.html`: `<main>` and the shutdown branch use `bg-background text-on-surface` instead of the never-defined
  `var(--atlas-bg)`.
- `auth-layout/banner` and `auth-layout/splash` recoloured to `primary-container` / `background` tokens.

---

## 5. Internationalisation

`public/i18n/en.json`, `fr.json`, `ar.json` (the three languages in `availableLangs`; `dar.json` untouched):

- New `home.*` tree: `hero`, `cities.names`, `cities.items.{casablanca,marrakech,tangier}`, `matches`,
  `discovery.items.*`, `planner.items.*`, `closing`.
- `nav.links.home` added.
- Footer: `footer.explore`, `footer.account`, `footer.legal` headings; description reworded to the design's
  "Beyond the game" line.

All three files validated with `JSON.parse`.

---

## 6. Verification performed

- `npx ng build --configuration development` — passes (AOT, `strictTemplates`), ~5 s.
- Compiled CSS spot-checked in `dist/frontend/browser/styles.css` for: `text-sandstone`, `bg-linear-to-r`,
  `am-title-md`, `bg-[#3dd68c]`, `min-h-[48px]`, `max-w-[1440px]`, `fill-atlas-forest`, `text-warm-ivory`,
  `bg-surface/95`, `[&.active]:border-primary`, `dark:fill-primary`.
- i18n JSON parse check for en/fr/ar.

`npm install --no-audit --no-fund` was run once because `qrcode-generator` was missing and blocked the build;
`package-lock.json` was unchanged.

---

## 7. Known gaps / not done

- **No visual review.** No browser is available in this environment (Chrome not found), so light/dark, the 7/5 city
  grid, mobile stacking and Arabic RTL are unverified against the prototype.
- **`app-navigation-bar` and `app-banner` are still mounted** in `app.html`. The migration guide marks them for removal,
  but they carry behaviour (route progress bar, unverified-session retry) that was not signed off for deletion, so they
  were only recoloured.
- **Un-migrated pages** still rely on `--atlas-*` variables that no longer exist anywhere: auth (login/register/verify),
  account, cities, matches, hotels, restaurants, places, transport, community, legal, admin. They will render mostly
  unstyled/monochrome until migrated; `.btn` is still undefined.
- Shared components still on Material icons or old tokens: `text-field`, `modal`, `toast`, `confirm-dialogue`,
  `error-message`, `placeholder`, `empty-message`, `google-auth-button`.
- Homepage cards are not wired to `cities.service.ts` / `matches.service.ts`.
- Pre-existing issues noticed but deliberately untouched: `app.routes.ts` account guard
  (`[authGuard].filter(a => !a)`), stray `shared/components/empty-message/.ts`, duplicate markdown specs.

## 8. Suggested next steps

1. Open `/` in a browser and tune spacing/typography against the prototype (light + dark + `ar`).
2. Migrate the auth pages (`auth-layout`, login, register, verify) — they are the next-highest-traffic entry points.
3. Replace `--atlas-*` usage page by page per §4.3 of `MIGRATION_GUIDE.md`, then delete the dead variables.
4. Wire the homepage city/match cards to the real services.
