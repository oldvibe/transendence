# AtlasMatch Frontend Migration Guide

**Current app:** Angular 21 standalone app in `frontend/src`
**Target design:** `frontend/designs`
**Status of this document:** analysis + plan only. No application source, config, or dependency was modified to produce it.

---

## 0. Scope, target resolution, and source of truth

### 0.1 There is no `frontend/new-design`

The task refers to `frontend/new-design`. **That directory does not exist.** The target design material lives in **`frontend/designs`**:

| Path | Contents |
| :--- | :--- |
| `frontend/designs/design_system/` | 67 `code.html` prototypes (the full product: shell, home, cities, matches, catalogs, trips, account, legal, errors, RTL) + `atlasmatch_design_system.md` |
| `frontend/designs/auth_system/` | 10 `code.html` auth prototypes (light/dark, desktop/mobile, validation states, Arabic RTL) + 5 markdown specs |
| `frontend/designs/light_mode.md` | Light-mode token reference (`--am-*` naming) |
| `frontend/designs/dark_mode.md` | Dark-mode token reference (`--am-*` naming) |
| `frontend/designs/typography.md` | Latin/Arabic type scale and font rules |

Inventory: **77 `code.html` files + 9 markdown files = 86 files.**

### 0.2 The design folder contains two *incompatible* design languages

This is the single most important finding in this analysis. The prototypes do not agree with each other, and the markdown specs do not agree with the prototypes.

| Aspect | `design_system/` prototypes + `design_system/atlasmatch_design_system.md` | `auth_system/` prototypes + root `light_mode.md` / `dark_mode.md` / `typography.md` |
| :--- | :--- | :--- |
| Prototype `<script id="tailwind-config">` display font | `Space Grotesk` | `Playfair` |
| Body/label font | `Inter` | `Alata` |
| Mono | `Red Hat Mono` | `Spline Sans Mono` |
| Light primary | `#366B0B` | `#006E05` |
| Dark primary | `#3DD68C` | `#4BE340` |
| Light background/surface | `#F7F5EF` (warm ivory) | `#FAF9F5` |
| Dark background/surface | `#040511` (stadium midnight) | `#0D150B` (stadium turf) |
| Light secondary | `#102D24` (atlas forest) | `#BB0013` (crimson) |
| Light error | `#C1272D` | `#BA1A1A` |
| Border radius `sm` | `6px` | `4px` |
| Brand extras | `stadium-midnight`, `atlas-forest`, `warm-ivory`, `sandstone`, `moroccan-crimson` | none |

Meanwhile **`frontend/src/styles.scss` already implements the `auth_system/` values** (`#006E05`, `#FAF9F5`, `#0D150B`, `#4BE340`, Playfair/Alata/Cairo/Spline Sans Mono). So the repository currently sits between the two systems.

**Resolution adopted by this guide (decide before Phase 1; do not start otherwise):**

1. **The `code.html` prototypes are the authoritative visual source.** They are the only artifact carrying machine-readable annotations (`data-design-text-token="headline-lg"`, `data-component-id="button-primary"`, `data-component-variant`), and they cover the whole product, not just auth.
2. **`frontend/designs/design_system/` wins over `frontend/designs/auth_system/`** because it is a superset (it contains its own login/register/RTL screens at `design_system/login_desktop/`, `design_system/register_desktop/`, `design_system/login_arabic_rtl/`), and because every non-auth screen only exists in the `design_system/` language. Migrating auth to Playfair and everything else to Space Grotesk would produce two products.
3. **Treat `frontend/designs/auth_system/*` and the 8 superseded markdown specs (5 under `auth_system/`, 3 at the `designs/` root: `light_mode.md`, `dark_mode.md`, `typography.md`) as reference only.** Keep them on disk until Phase 5, then remove.
4. Where a prototype and a markdown file disagree *within* `design_system/` (they do — see §7.1), **the prototype's embedded tailwind config wins**, because that config is what the rendered screenshots were built from.

> If product/design actually intends Playfair + `#FAF9F5` as canonical, the plan still applies but every hex/font row in §3 flips back to the `auth_system` column. Make that call explicitly; a mixed migration is not viable.

### 0.3 The app is already mid-migration, and currently visually broken

Commit `c6c9340 frontend: Start new frontend Design` replaced `frontend/src/styles.scss` (920 lines changed) with the `--am-*` AtlasMatch token layer and touched `app.html`, `navbar.html`, `home.html`, `profile-dropdown.html/.ts`. It did **not** migrate the templates.

Concrete consequences, verified by search:

- **41 files** still reference the legacy `--atlas-*` / `var(--border)` / `var(--text)` variables; **565** `--atlas-*` references remain in templates.
- **No `--atlas-*` custom property is defined anywhere in `frontend/src`.** No `--atlas-bg:`, no `--border:`, no `--surface:`, no `--text:`. The only definitions that ever existed are in the stale build artifact `frontend/dist/frontend/browser/styles-QSJP3OBD.css`, which also shows the previous font stack (`DM Sans`, `Barlow Condensed`, `Audiowide`).
- The `.btn`, `.btn.primary`, `.btn.secondary`, `.btn.danger` classes used throughout `login.html`, `register.html`, `account.html`, `confirm-dialogue.html` are **not defined in any `.scss` in `frontend/src`**. Only `.nav-link` survives (`frontend/src/app/core/layout/navbar/navbar.scss`).
- 7 legacy variables were never defined even before the reset: `--atlas-filter-border`, `--atlas-card-border-soft`, `--atlas-success`, `--atlas-accent-on`, `--atlas-primary`, `--atlas-toast-warning-text`, `--atlas-border-success`.

**Implication:** Phase 1 is not cosmetic. Until the token layer and the `var(--atlas-*)` references are reconciled, most screens render with transparent backgrounds, default borders, and inherited fonts. Do not attempt page-by-page restyling before that is done.

### 0.4 Recommended token architecture (do not copy the prototypes literally)

The prototypes express theming as prefixed utility pairs:

```html
class="bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface"
```

The current app expresses theming as **one** theme-agnostic utility backed by a variable that flips on `[data-theme]`:

```html
class="bg-surface text-on-surface"   <!-- --color-surface -> var(--am-surface) -->
```

**Keep the current approach.** It halves the class strings, keeps Angular templates readable, and is already wired through `@theme inline` in `frontend/src/styles.scss`. The migration is then mostly *changing variable values and adding missing variables*, not rewriting utilities on every element.

Where the prototypes use a *pair* that has no semantic equivalent (`bg-stadium-midnight`, `text-sandstone`), add fixed brand tokens (§3.1) that do not flip between themes.

---

## 1. Executive Summary

**What changes architecturally**

| Dimension | Current (`frontend/src`) | Target (`frontend/designs/design_system`) |
| :--- | :--- | :--- |
| Styling method | SCSS + Tailwind v4 `@theme inline`, CSS custom properties, Angular Material M3 token bridge | Static HTML + Tailwind (CDN config in each file), semantic color roles, `light-*`/`dark-*` prefixed utilities |
| Token layer | `--am-*` variables (auth_system values), partially orphaned `--atlas-*` variables in templates | `--am-*` in `light_mode.md`/`dark_mode.md`, but prototypes use `light-*`/`dark-*` |
| Theme switch | `[data-theme="light"]` / `:root.dark, [data-theme="dark"]`, toggled by `ThemeService` | `.dark` class on `<html>` (inline `onclick="document.documentElement.classList.toggle('dark')"`) |
| Typography | Playfair (display) / Alata (body) / Cairo (AR) / Spline Sans Mono — **none of which are loaded** in `frontend/src/index.html` | Space Grotesk (display/headline/title) / Inter (body/label) / Red Hat Mono, plus Material Symbols Outlined |
| App shell | 4 stacked full-width bars: `app-navbar` + `app-navigation-bar` + `app-splash` + `app-banner`, then `main`, then `app-footer` (`frontend/src/app/app.html`) | One sticky header (`h-20` desktop / `h-16` mobile) with wordmark, inline nav, language pill, theme button, auth CTAs; one 4-column footer; page content in `max-w-[1440px]` |
| Page container | `max-w-7xl` (1280px) + `px-4 sm:px-6 lg:px-8`, `py-8` | `max-w-[1440px]` + `px-6 lg:px-12`, `py-12`, section rhythm `py-16 lg:py-20` |
| Page identity | Text-only headings, `text-4xl font-bold`, eyebrow `text-xs uppercase tracking-[0.14em]` | Editorial: colored `w-6 h-0.5` rule + uppercase `label-sm` eyebrow + `headline-lg` display heading + `body-lg` deck, separated by a `border-b` |
| Cards | Bordered `rounded-lg`/`rounded-2xl`, heavy shadow (`shadow-lg shadow-black/10`, custom `--atlas-card-shadow`) | Tonal layering: `rounded-lg`/`rounded-xl`, `1px outline-variant` border, **no drop shadows**; hero/media cards get `stadium-midnight` scrim + `h-56` image |
| Density language | Tailwind defaults, ad-hoc (`min-h-11`, `p-5`, `gap-6`) | Explicit scale: `gutter-xs 4` … `gutter-xl 32`, `section 48`, `page-margin 24`; 48px min touch targets on auth, 40–44px on app chrome |
| Icons | `mat-icon` (Material Icons font) + inline SVG | `material-symbols-outlined` ligatures (`mail`, `lock`, `contrast`, `arrow_forward`, `stadium`, `travel_explore`…) |
| Content | Transloco keys (`t('auth.login.title')`, `t('citiesPage.title')`), 3 locales (en/fr/ar) + `dar` catalog | Hard-coded English strings, `<html lang="en">` only |
| i18n direction | `[dir]="language.dir()"` on the root wrapper, RTL safeguards in `styles.scss` | Arabic prototypes exist (`r01`…`r06`, `login_arabic_rtl`, `404_offside_arabic_rtl`) but only as separate files |

**What stays the same:** all business logic, signals, services, guards, interceptors, routing table, STOMP/WebSocket wiring, Google Identity auth, CDK overlay system, and Transloco plumbing. The design folder contains **no application code** — every prototype is inert HTML with inline `onclick` handlers and `setTimeout` fake loading. Nothing in it is reusable verbatim.

**Headline risks:** undefined legacy variables (§0.3), the `ThemeService` dark-mode selector mismatch (§7.4), orphaned fonts, remote-only imagery, and the Space-Grotesk-vs-Playfair conflict (§0.2).

---

## 2. Dependencies, Assets & Configuration

### 2.1 Packages

**Nothing needs to be added.** The design is plain HTML + Tailwind; the app already has everything required:

| Package | Version in `frontend/package.json` | Needed for | Action |
| :--- | :--- | :--- | :--- |
| `tailwindcss` / `@tailwindcss/postcss` / `postcss` | `^4.3.3` / `^4.3.3` / `^8.5.31` | Target's utility vocabulary | **Keep** (v4, `@theme inline` already used) |
| `@angular/material` / `@angular/cdk` | `^21.2.14` | `mat-icon`, `mat-menu`, `Overlay`, `BreakpointObserver`, `BidiModule` | **Keep** |
| `@jsverse/transloco` | `^8.4.0` | All current copy | **Keep** — target text must become keys |
| `qrcode-generator` | `^2.0.4` | 2FA screen (`design_system/s28_two_factor_authentication_2fa`) | **Keep** |
| `@stomp/stompjs` | `^7.3.0` | Real-time | **Keep** |

| Candidate | Verdict |
| :--- | :--- |
| `@fontsource/*` | Not required. Fonts can come from Google Fonts `<link>` as the prototypes do. Only adopt if self-hosting is a requirement. |
| `lucide`/`heroicons` | **Do not add.** The target uses Material Symbols, which pairs with the existing `mat-icon`. |
| `tailwind-merge` / `clsx` | Not needed; no target component takes a composed class list. |

> Removal candidates are deferred to Phase 5: none of the dependencies above is unused today.

### 2.2 Fonts

`frontend/src/index.html` currently loads **only** `Roboto:wght@300;400;500` and `Material Icons`. None of the fonts referenced by `styles.scss` (`Playfair`, `Alata`, `Cairo`, `Spline Sans Mono`) is loaded, so every display heading silently falls back to a generic serif.

Target stack (from the `design_system` prototypes' `<link>` tags; **60 of 67** files load exactly this pair, e.g. `frontend/designs/design_system/signature_homepage_beyond_the_game/code.html`):

```html
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<!-- Latin UI + display (all design_system prototypes) -->
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&family=Red+Hat+Mono:wght@500&family=Space+Grotesk:wght@600;700&display=swap" rel="stylesheet">
<!-- Icons -->
<link href="https://fonts.googleapis.com/css2?family=Material+Symbols+Outlined:wght,FILL@100..700,0..1&display=block" rel="stylesheet">
<!-- Arabic (required by r01–r06 / *_arabic_rtl; not present in any prototype <link>) -->
<link href="https://fonts.googleapis.com/css2?family=Cairo:wght@400;600;700&display=swap" rel="stylesheet">
```

Notes:
- **The 7 auth prototypes under `design_system/` load the wrong webfonts.** `auth_component_sheet`, `login_desktop`, `login_mobile`, `login_arabic_rtl`, `register_desktop`, `register_mobile`, `validation_server_error_loading_states` all request `family=Commissioner` + `family=Red+Hat+Display` while their embedded Tailwind config declares `Inter` + `Space Grotesk`. In those files `font-display`/`font-body` resolve to Space Grotesk/Inter, neither of which is loaded, so the screenshots fall back to a generic sans. **Do not infer the auth font from those `<link>` tags** — use `Inter` + `Space Grotesk` as everywhere else.
- `frontend/designs/typography.md` asks for `Playfair` + `Alata` + `Cairo` + `Spline Sans Mono`; `frontend/designs/auth_system/atlasmatch_typography_latin_arabic.md` asks for the same. Under the §0.2 decision, only **Cairo** (Arabic) is retained from those specs; Playfair/Alata/Spline Sans Mono are dropped.
- Weight gaps to watch: Space Grotesk is loaded at `600;700` but the target's `title-md` token is `font-weight: 700` and body/labels are Inter `400/600/700`. `label-sm` needs Inter `700` — it is included.
- Do **not** add `font-display: swap` handling manually; `&display=swap` is already in the URL.

### 2.3 Icons

- **Current:** `mat-icon` with `Material Icons` (e.g. `frontend/src/app/core/layout/navbar/navbar.html` uses `login`, `person_add`, `language`, `light_mode`, `dark_mode`, `menu`, `close`; `profile-dropdown.html` uses `person`, `travel_explore`, `logout`).
- **Target:** `material-symbols-outlined` with a different glyph vocabulary: `contrast`, `mail`, `lock`, `visibility` / `visibility_off`, `person`, `expand_more`, `arrow_forward`, `arrow_back`, `hotel`, `restaurant`, `explore`, `train`, `sports_soccer`, `stadium`, `location_city`, `inbox`, `error`, `warning`, `info`, `check_circle`, `refresh`, `menu`.
- **Action:** keep `mat-icon` as the wrapper and switch the font family to Material Symbols Outlined, or add a tiny `app-icon` primitive. Mapping table needed for: `login`→`login` (exists), `person_add`→`person_add` (exists), `language`→`language` (exists), `light_mode`/`dark_mode`→`contrast` (**changes visual meaning: prototypes use a single contrast toggle, not sun/moon**), `travel_explore`→`travel_explore` (exists), `sync` (spinner) → keep.
- All icons in the prototypes are decorative and already carry `aria-hidden="true"`; preserve `aria-label` on icon-only buttons.

### 2.4 Static assets

| Asset | Current | Target source | Action |
| :--- | :--- | :--- | :--- |
| Stadium hero | `frontend/public/assets/images/hero/stadium-molay-abdellah.jpg` | `design_system/signature_homepage_beyond_the_game/code.html` `<img src="https://lh3.googleusercontent.com/aida/ALJJyrCes1nsQ…">` | Keep current file; it already depicts the Rabat stadium. Target needs **6 host-city photos** (Casablanca, Rabat, Marrakech, Tangier, Fez, Agadir) + 1 lifestyle shot for "Local discovery". |
| Auth aside | `frontend/public/assets/images/hero/stadium-molay-abdellah.jpg` (via `auth-layout.html`) | `design_system/login_desktop/code.html` `<img src="https://lh3.googleusercontent.com/aida/ALJJyrDHHeDn…">` | Keep current file. |
| Zellige pattern | `frontend/public/assets/images/zellige/zellige-dark.svg`, `…/zellige-light.svg`; also an inline CSS background in `home.scss` | Inline SVG only, 4 markups: hero corner motif (rect + rotated rect + circle), avatar-card motif, image-fallback motif | Extract once into a shared `app-zellige-motif` component or an SVG sprite. |
| Flags | `frontend/public/assets/flags/svg/*.svg` + `codes.json` | Not used anywhere in the designs | **Keep, unused by target.** Match cards show "To be decided" placeholders. |
| Favicon | `frontend/public/favicon.ico` | Reference is `favicon.svg` in `frontend/src/index.html` (file missing) | Fix reference or add `favicon.svg` derived from the brand crest SVG. |
| Brand crest | Text-only wordmark (`Atlas<span>Match</span>` in `Audiowide` in `navbar.html`, `footer.html`, `auth-layout.html`) | 36×36 SVG crest: `rect rx=10` + 4-point star path + crimson dot, next to `font-display text-title-md` "AtlasMatch" | Create one `app-logo` component; delete the 3 duplicated wordmark blocks. |

**All imagery in `frontend/designs` is a remote `lh3.googleusercontent.com/aida/...` URL.** These are ephemeral, unversioned, and unusable in production. Every image must be downloaded or replaced before Phase 4 lands.

### 2.5 Build & style configuration

| Config | Current state | Required change |
| :--- | :--- | :--- |
| `frontend/.postcssrc.json` | `{ "plugins": { "@tailwindcss/postcss": {} } }` | **No change.** |
| `frontend/angular.json` | Single global stylesheet `src/styles.scss`; assets from `public/` and `src/app/features/legal/content` → `/legal-content`; production budget 500 kB warn / 1 MB error, `anyComponentStyle` 4 kB warn / 8 kB error | **No change expected.** Watch the 8 kB per-component style budget: target card/page markup is class-heavy, so keep utility classes in templates and avoid moving them into `.scss`. |
| `frontend/tsconfig.json` | `paths: { "@/*": ["./src/app/*"] }`, `strict`, `strictTemplates`, `noPropertyAccessFromIndexSignature` | **No change.** Used by e.g. `frontend/src/app/shared/components/modal/modal.ts` (`@/core/overlay/...`). |
| `frontend/src/styles.scss` | Full `--am-*` light/dark layer, `@theme inline` mapping, `@custom-variant dark (&:where(.dark, .dark *, [data-theme="dark"], [data-theme="dark"] *))`, Material M3 bridge, `.am-*` type utilities, `.am-form-alert-error`, `.am-btn-google` | **Phase 1 target.** Update token *values* to §3, add missing roles (`surface-dim`, `surface-bright`, brand tokens), add `radius-lg/xl`, add `--font-heading`/`--font-label` aliases, replace `.am-*` type utilities with the new scale. Keep `@custom-variant dark` as-is. |
| `frontend/transloco.config.ts` | `rootTranslationsPath: 'public/i18n/'`, `langs: ['en','fr','ar']` | **No change.** New copy must land in `frontend/public/i18n/{en,fr,ar}.json`. |
| Tailwind theme extension | Only `@theme inline` in `styles.scss`; **no `tailwind.config.js`** (v4 inline) | Add new tokens as `--color-*`, `--radius-*`, `--font-*`, `--breakpoint-*` inside `@theme inline`. |

**Do not copy the prototypes' `<script id="tailwind-config">` CDN blocks.** They are per-file duplicates of the same config; the app owns a single `@theme`.

**Dead Tailwind classes to remove while touching shells:** `navbar.html` uses `nav-md:gap-3 nav-md:px-3 nav-md:px-10`, but no `--breakpoint-nav-md` is defined (no `breakpoint` declaration exists in `frontend/src`). Those utilities generate nothing, and the template has duplicate `nav-md:px-*` on the same element.

---

## 3. Design System & Token Mapping

All "Current" values are from `frontend/src/styles.scss`. All "New" values are from the `design_system` prototypes' embedded Tailwind config (identical across all 67 files; cross-checked against `frontend/designs/light_mode.md`/`dark_mode.md` where noted).

### 3.1 Colors — brand & fixed

| Token | Current | New (design_system) | Usage in target |
| :--- | :--- | :--- | :--- |
| brand green | `--am-brand-green: #1ec21e` | `brand-green` `#1EC21E` | Hero rule accents, decorative dashes |
| brand red | `--am-brand-red: #ff3030` | `brand-red` `#C1272D` | Crest dot, second rule dash |
| — | *(absent)* | `stadium-midnight` `#040511` | Hero canvas, media-card base, dark surfaces |
| — | *(absent)* | `atlas-forest` `#102D24` | Crest tile, closing CTA band |
| — | *(absent)* | `warm-ivory` `#F7F5EF` | Text on midnight surfaces, light surface |
| — | *(absent)* | `sandstone` `#D8C7A8` | Eyebrows on dark, dark-mode `secondary` |
| — | *(absent)* | `moroccan-crimson` `#C1272D` | Crest dot, decorative dashes |

Add as non-flipping tokens (`--am-stadium-midnight`, `--am-atlas-forest`, `--am-warm-ivory`, `--am-sandstone`, `--am-moroccan-crimson`) plus `@theme` colors `--color-stadium-midnight`, etc.

### 3.2 Colors — semantic roles, light mode

| Semantic role | Current `:root` | New `light-*` | Delta |
| :--- | :--- | :--- | :--- |
| `primary` | `#006E05` | `#366B0B` | darker, more olive |
| `on-primary` | `#FFFFFF` | `#FFFFFF` | same |
| `primary-container` | `#1EC21E` | `#E2F2D5` | **role change: vivid green → pale tint** |
| `on-primary-container` | `#004802` | `#163300` | darker |
| `secondary` | `#BB0013` (crimson) | `#102D24` (forest) | **role change** |
| `on-secondary` | `#FFFFFF` | `#FFFFFF` | same |
| `secondary-container` | `#FFDAD6` | `#EBE6DA` | crimson tint → warm stone |
| `on-secondary-container` | `#690006` | `#102D24` | — |
| `error` | `#BA1A1A` | `#C1272D` | warmer crimson |
| `on-error` | `#FFFFFF` | `#FFFFFF` | same |
| `error-container` | `#FFDAD6` | `#FDE8E8` | pinker |
| `on-error-container` | `#93000A` | `#7F1418` | — |
| `background` | `#FAF9F5` | `#F7F5EF` | warmer, dimmer |
| `on-background` | `#161E13` | `#101A14` | cooler ink |
| `surface` | `#FAF9F5` | `#F7F5EF` | same as background |
| `surface-dim` | *(absent)* | `#E5E1D6` | **new** |
| `surface-bright` | *(absent)* | `#FFFFFF` | **new** |
| `surface-container-lowest` | `#FFFFFF` | `#FFFFFF` | same |
| `surface-container-low` | `#F3F2EC` | `#F1EEE6` | — |
| `surface-container` | `#ECEAE2` | `#EBE7DD` | — |
| `surface-container-high` | `#E5E3DA` | `#E3DFD3` | — |
| `surface-container-highest` | `#DDDAD0` | `#D8C7A8` | **becomes sandstone** |
| `on-surface` | `#161E13` | `#101A14` | — |
| `on-surface-variant` | `#454E41` | `#445048` | — |
| `outline` | `#70786B` | `#6E7870` | — |
| `outline-variant` | `#D5D3C9` | `#D4CFC2` | — |
| `inverse-surface` | `#161E13` | `#040511` | midnight |
| `inverse-on-surface` | `#FAF9F5` | `#F7F5EF` | — |

### 3.3 Colors — semantic roles, dark mode

| Semantic role | Current `:root.dark` | New `dark-*` | Delta |
| :--- | :--- | :--- | :--- |
| `primary` | `#4BE340` | `#3DD68C` | **hue shift: acid green → emerald/mint** |
| `on-primary` | `#003A01` | `#042917` | — |
| `primary-container` | `#1EC21E` | `#102D24` | **role change: vivid → forest** |
| `on-primary-container` | `#004802` | `#B9F5D8` | **inverted: dark text → light mint** |
| `secondary` | *(absent in dark block)* | `#D8C7A8` | **new: sandstone** |
| `on-secondary` | *(absent)* | `#1B160D` | **new** |
| `secondary-container` | *(absent)* | `#1E2B25` | **new** |
| `on-secondary-container` | *(absent)* | `#D8C7A8` | **new** |
| `error` | `#FFB4AB` | `#F88B8E` | — |
| `on-error` | `#690005` | `#54090C` | — |
| `error-container` | `#93000A` | `#7F1418` | — |
| `on-error-container` | `#FFDAD6` | `#FDE8E8` | — |
| `background` / `surface` | `#0D150B` | `#040511` | **green-black → blue-black** |
| `surface-dim` | *(absent)* | `#040511` | **new** |
| `surface-bright` | *(absent)* | `#223029` | **new** |
| `surface-container-lowest` | `#081007` | `#080B18` | blue-shifted |
| `surface-container-low` | `#161E13` | `#0F1714` | — |
| `surface-container` | `#1A2217` | `#17211C` | — |
| `surface-container-high` | `#242C21` | `#1E2B25` | — |
| `surface-container-highest` | `#2E372B` | `#273730` | — |
| `on-surface` | `#F2F6EE` | `#F2F4F0` | — |
| `on-surface-variant` | `#BCCBB3` | `#B5C2BA` | less green |
| `outline` | `#86957F` | `#7D8C83` | — |
| `outline-variant` | `#2E372B` | `#2C3B34` | — |
| `inverse-surface` | *(absent)* | `#F7F5EF` | **new** |
| `inverse-on-surface` | *(absent)* | `#101A14` | **new** |

**Do not forget the `-container` role inversions.** `primary-container` currently means "the vivid brand green" in both themes; in the target it means "the subtle tinted plate" (light `#E2F2D5`, dark `#102D24`). Any component using `bg-primary-container` as a fill (e.g. badge pills in the target) will invert from `on-primary-container` text to `primary` text depending on implementation. Audit `--am-primary-container` consumers (`frontend/src/styles.scss` maps it into `--mat-sys-primary-container`).

### 3.4 Legacy `--atlas-*` → new token mapping (for the 41 files that still use them)

This is the mechanical part of Phase 1. Map every legacy reference to the semantic token that carries the **same intent**, not the same hex.

| Legacy variable | Used for | Map to |
| :--- | :--- | :--- |
| `--atlas-bg` | page background, input background base | `--am-surface` |
| `--atlas-surface` | card/tinted panel backgrounds | `--am-surface-container-low` |
| `--atlas-text` | primary text | `--am-on-surface` |
| `--atlas-muted` | secondary/deck text | `--am-on-surface-variant` |
| `--atlas-accent` | eyebrows, active nav, links, hover borders, focus rings, "primary" buttons | `--am-primary` |
| `--atlas-accent-on` | text on accent fill | `--am-on-primary` |
| `--atlas-primary` | links ("Terms"/"Privacy") | `--am-primary` |
| `--atlas-border` / `--border` | card/divider borders | `--am-outline-variant` |
| `--atlas-filter-border` | form control borders | `--am-outline` |
| `--atlas-input-bg` | input fill | `--am-surface-container-lowest` |
| `--atlas-input-border` | input focus border | `--am-primary` |
| `--atlas-border-error` / `--atlas-input-error-border` | invalid field border | `--am-error` |
| `--atlas-border-success` | valid field border | *(no target equivalent — see §7.6)* |
| `--atlas-error` | inline error text | `--am-error` |
| `--atlas-card` / `--atlas-card-bg` | card fill | `--am-surface-container-lowest` |
| `--atlas-card-border` / `--atlas-card-border-soft` | card outline | `--am-outline-variant` |
| `--atlas-card-shadow` | drop shadow | *(remove — target uses outlined tonal layers)* |
| `--atlas-button-bg` | primary button fill | `--am-primary` |
| `--atlas-button-text` | primary button label | `--am-on-primary` |
| `--atlas-button-hover` | primary hover | `--am-secondary` (target hover is `hover:bg-light-secondary`) |
| `--atlas-dropdown-bg` / `--atlas-dropdown-shadow` | overlay panels | `--am-surface-container-lowest` + `--am-outline-variant`, no shadow |
| `--atlas-toast-*-bg/border` | toast variants | `--am-surface-container-lowest` / semantic borders |
| `--atlas-nav-border` | header divider | `--am-outline-variant` |
| `--atlas-brand-green` / `--atlas-brand-red` | wordmark | `--am-brand-green` / `--am-brand-red` |
| `--atlas-font` | body font | `--am-font-body` |
| `--atlas-display-font` | headings | `--am-font-display` |

Also delete `/80`, `/50`, `/20` opacity suffixes that become invalid after mapping (e.g. `bg-[var(--atlas-bg)]/80` in `splash.html`, `bg-[var(--atlas-accent)]/50` in `banner.html`) — Tailwind cannot apply an opacity modifier to an arbitrary `var()` color. Use `color-mix()` or a dedicated token.

### 3.5 Typography

Fonts under the §0.2 decision: **Space Grotesk** (display/headline/title), **Inter** (body/label), **Red Hat Mono** (mono), **Cairo** (Arabic display + body), Space Grotesk wordmark in both LTR and RTL (`typography.md`'s "wordmark stays Latin" rule survives).

| Token | Current (`styles.scss` `.am-*`) | New (`design_system` tailwind config) |
| :--- | :--- | :--- |
| `display-lg` | 48 / 54 / −0.5, Playfair 700 | **56 / 62 / −1.2**, Space Grotesk 700 |
| `display-lg-mobile` | 32 / 38 / −0.25 | 32 / 38 / −0.5, 700 |
| `headline-lg` | 36 / 42 / −0.25 | **38 / 44 / −0.6**, 700 |
| `headline-lg-mobile` | 28 / 34 / −0.25 | 28 / 34 / −0.3, 700 |
| `headline-md` | 24 / 30 / 0, 600 | **removed** → replaced by `headline-sm` |
| `headline-sm` | *(absent)* | 24 / 30 / −0.2, 700 |
| `title-lg` | 18 / 26 / 0, 400 | **removed** → `title-md` |
| `title-md` | *(absent)* | 18 / 24 / −0.1, 700 |
| `body-lg` | 16 / 24 | 16 / 24, Inter 400 |
| `body-md` | 14 / 21 | 14 / 20 |
| `body-sm` | *(absent)* | 13 / 18 |
| `label-lg` | 14 / 20 / +0.1, 400 | **15 / 20 / 0, 600** |
| `label-md` | 12 / 16 / +0.4, 400 | **13 / 18 / +0.1, 600** |
| `label-sm` | 12 / 16 / +0.5, 400 | 12 / 16 / **+0.8, 700** |
| `mono-sm` | 12 / 16, 400, Spline Sans Mono | 12 / 16, **500**, Red Hat Mono |

Notes:
- `styles.scss` also nests RTL overrides inside `.am-title-lg`, `.am-label-lg`, `.am-label-md`, `.am-label-sm` (Arabic gets `font-weight: 600` / `letter-spacing: 0`). The target already sets 600/700 weights for labels, so the LTR/RTL weight divergence narrows; keep the **`letter-spacing: 0` in Arabic** rule — it is a hard requirement in `frontend/designs/typography.md` §5 and matches the existing global `[dir="rtl"] * { letter-spacing: 0 !important; }` in `styles.scss` §6.
- Target headings are frequently combined as `font-headline text-headline-lg-mobile lg:text-headline-lg` (responsive token swap). Reproduce that in `.am-headline-lg` via a media query, or keep using `text-*` utilities and stop using the `.am-*` classes.
- **Recommendation:** retire the `.am-*` typography utility layer in favour of `@theme` font-size tokens (`--text-headline-lg: 38px` + line-height + tracking), because the target mixes tokens responsively. Keeping both invites drift.

### 3.6 Spacing, radii, elevation, motion

| Dimension | Current | New | Action |
| :--- | :--- | :--- | :--- |
| Spacing scale | Tailwind default (`--spacing: .25rem`) + ad-hoc values | Same 4 px base; named tokens `gutter-xs 4`, `gutter-sm 8`, `gutter-md 16`, `gutter-lg 24`, `gutter-xl 32`, `section 48`, `page-margin 24` | Optional: register as `--spacing-gutter-*`/`--spacing-section`. Section rhythm (`py-16 lg:py-20`) matters more than the names. |
| Radius `sm` | `4px` | **`6px`** | change `--am-radius-sm` |
| Radius `DEFAULT` | `10px` | `10px` | same |
| Radius `md` | `12px` | `12px` | same |
| Radius `lg` | *(absent)* | `16px` | **add** `--am-radius-lg` |
| Radius `xl` | *(absent)* | `24px` | **add** `--am-radius-xl` |
| Radius full | — | `9999px` | use `rounded-full` |
| Shadows | `shadow-sm`, `shadow-lg shadow-black/10`, custom `--atlas-card-shadow` (multi-layer) | **None for structure.** Only overlays/modals keep depth; hero/media use gradient scrims | Remove card shadows; use `border border-outline-variant` + tonal steps |
| Borders | `1px` mixed colors, some `border-[var(--atlas-text)]/15` | `1px solid outline-variant` everywhere; `border-b` for section rules; `border-t` for card footers | Normalize |
| Motion | `--am-duration-state: 120ms` only; ad-hoc `transition`/`hover:-translate-y-0.5`/`hover:brightness-105` | `duration-state-change 120ms ease-out`, `duration-surface-enter 240ms cubic-bezier(0.2,0,0,1)`; hover = color change only, **no lift, no brightness** | Add `--duration-surface`, `--ease-surface`; delete `hover:-translate-y-*` and `hover:brightness-*` |
| Focus | `focus-visible:ring-2 ring-[var(--atlas-accent)]`, `outline-2 outline-offset-2` | `2px primary` ring/border + `ring-primary/20` soft ring; `ring-offset-2 ring-offset-surface` on filled buttons | Standardize one focus recipe |

Copy-to-clipboard rule is intentionally absent from the target (no `copy` affordance); do not add.

### 3.7 Breakpoints & layout grid

| Aspect | Current | New | Action |
| :--- | :--- | :--- | :--- |
| Breakpoints | Tailwind defaults (`sm 640`, `md 768`, `lg 1024`, `xl 1280`) **plus a dead `nav-md:` prefix** and a JS `(min-width: 1286px)` desktop-nav switch in `navbar.ts` | Tailwind defaults only; nav collapses at `lg` (`hidden lg:flex` / `lg:hidden`) | Delete `nav-md:` classes; change `BreakpointObserver.observe('(min-width: 1286px)')` to `(min-width: 1024px)` in `frontend/src/app/core/layout/navbar/navbar.ts` |
| Page container | `max-w-7xl` (1280) | `max-w-[1440px]` | update shells: `frontend/src/app/core/layout/navbar/navbar.html`, `footer.html`, and every `<main>` (cities, matches, catalog, account, restaurants, notices) |
| Page padding | `px-4 sm:px-6 lg:px-8` | `px-6 lg:px-12` (mobile header `px-6`) | — |
| Page vertical rhythm | `py-8` / `py-10` | `py-12`, sections `py-16 lg:py-20` | — |
| Grid | `grid-cols-1 gap-6 lg:grid-cols-2` (cities), `grid-cols-2 gap-6` (matches) | cities `grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6`; matches `grid-cols-1 md:grid-cols-3`; home editorial `lg:grid-cols-12` (7/5 split); account `lg:grid-cols-12` (3-col nav + 9-col content); catalog `lg:grid-cols-3` | Update per-page grids |
| Auth layout | `grid-cols-[minmax(22rem,0.9fr)_minmax(0,1.1fr)]` | `grid-cols-1 lg:grid-cols-2` (50/50), form column `max-w-md`, aside `p-4` + `rounded-xl` framed image `min-h-[720px]` | Update `auth-layout.html` |
| Header height | `min-h-16` (`h-16`) | `h-20` desktop, `h-16` mobile | — |
| Touch targets | `min-height: 48px` forced on all `button`/`a[role=button]` below 768px (`styles.scss` §8) | 48px on auth inputs/buttons; 40–44px in app chrome (`min-h-[40px]`, `min-h-[44px]`) | The blanket 48px rule will visually break the target's compact app chrome. Narrow it to `.am-touch-target` + auth forms. |

---

## 4. Component-by-Component Migration Plan

Legend for **Action**: `Refactor in place` = keep class/file, change template + styles; `Replace` = swap implementation for a new one; `Create new` = no current equivalent; `Deprecate/Remove` = delete.

### 4.1 Primitives (`frontend/src/app/shared/components`)

| Current file(s) | Target reference | Final target | Action | API & behavior notes |
| :--- | :--- | :--- | :--- | :--- |
| `text-field/text-field.ts|html|scss` (`app-text-field`) | `design_system/c01_c22_…/code.html` C06/C07; `design_system/login_desktop`, `design_system/register_desktop`, `design_system/validation_server_error_loading_states`, `auth_system/5._validation_error_loading_states` | same path | **Refactor in place** | Inputs: `label, type, placeholder, autocomplete, className, id, ariaInvalid, ariaDescribedBy, errorMessages`, output `blur`; implements `ControlValueAccessor`. **Keep the CVA and `errorMessages` contract** — `login.html`, `register.html`, `account.html`, `matches.html`, `confirm-dialogue.html` all bind to it. Change only markup: add 48px min height, leading icon slot (`mail`/`lock`/`person`), trailing password-toggle button (`visibility`/`visibility_off` + `aria-label` swap), `label-md` label, `body-sm` hint, `error` border + `error-container` message row with icon. The `className` input currently receives long utility strings from callers — replace those call sites with a single `variant`/`icon` input so styling stops living in page templates. |
| `text-field` invalid/valid classes | `auth_system/5._validation_error_loading_states`, `design_system/validation_server_error_loading_states` | same | **Refactor in place** | `text-field.scss` uses `--atlas-border-error` / `--atlas-border-success`; remap to `--am-error` and add a success token (§7.6). |
| `avatar/avatar.ts|html|scss` | `s24_d_account_profile_desktop`, `s31_profile_dropdown…` | same | **Refactor in place** | Inputs `src, displayName, alt, size, loading, eager`. Target renders a 36px circle in the dropdown and a 96/112px avatar with dashed placeholder ring on the account page. Keep `size` input; add the dashed-empty-ring variant (currently duplicated inline in `account.html`). |
| `dropdown/dropdown.ts|html|scss` + `dropdown-container.ts` | `design_system/s31_profile_dropdown_navigation_states`, `signature_homepage…` (Explore menu) | same | **Refactor in place** | Inputs `links, origin, alignment, panelClass`; CDK-overlay based with `panelId`, `isOpen()`, `toggle()`, `onTriggerKeydown()`. **Preserve the keyboard/aria contract** (`aria-haspopup`, `aria-expanded`, `aria-controls`, Escape/arrow handling) — the prototypes have none (static `aria-expanded="false"`). Restyle to `rounded-lg`, `surface-container-lowest`, `outline-variant`, `p-2`, 44px rows. |
| `modal/modal.ts|html|scss` (`app-modal`) | `s20_edit_trip_form_desktop`, `s22_delete_trip_confirmation_desktop` | same | **Refactor in place** | Inputs `ariaLabel, backdrop, backdropBlur`; output `closed`. CDK `Overlay` + `DirectionalOverlayService`, Escape/backdrop close, `role="dialog" aria-modal`. **Keep logic untouched**; restyle `.modal` to `rounded-xl`, `surface-container-lowest`, `border`, `p-6 sm:p-9`. Keep `app-modal-backdrop-blur` class. |
| `confirm-dialogue/confirm-dialogue.ts|html|scss` | `s22_delete_trip_confirmation_desktop`, `s23_delete_trip_confirmation_mobile`, `s29/s30_delete_account_*` | same | **Refactor in place** | Takes a `config` (prompt, confirm, cancel, `typed` challenge) and a `typedValue` control; `cancel()`, `confirm()`, `canConfirm()`. **Business rule to preserve:** typed-confirmation gating. Replace the `--atlas-*` classes with the destructive recipe `bg-error text-on-error` + `bg-error-container text-on-error-container` banner. |
| `ctx-prompt/ctx-prompt.ts|html|scss` | *(no direct prototype)* | same | **Refactor in place** | `title` input only. Restyle; do not change the dismissible behavior (`appDismissible` in `shared/models/dismissable.ts`). |
| `toast/toast.ts|html|scss` (`app-toast-container`) | `design_system/c01…` C09 alert; `validation_server_error_loading_states` | same | **Refactor in place** | Driven by `NotificationService`; uses Angular `animate.enter/.leave` and `mat-icon` per type. Restyle to `surface-container-lowest` + semantic left accent; keep `role="alert"` for `error`, `status` otherwise, and the close-button `aria-label`. |
| `empty-message/empty-message.ts|html|scss` | `design_system/s04_d…` "STATE 3: EMPTY", C22 | same | **Replace** | Inputs `title, description` (Transloco keys, piped). Target empty states are a centred `p-12` panel with a 40px icon, `headline-sm` title, `body-md` deck, and a primary CTA. Current markup is an inline `p-4` boxed row. Note the stray file `empty-message/.ts` — delete it. |
| `error-message/error-message.ts|html|scss` | `design_system/s04_d…` "STATE 4: ERROR & RETRY", `s37_system_error_pages_*` | same | **Replace** | Inputs `errorMessageTitle, errorMessageDescription, retry, retryFn`. Target = `error-container` panel, `headline-sm` + icon + `Retry` button with `refresh` icon. Keep the `retryFn` callback (used by `matches.html`). |
| `placeholder/placeholder.ts|scss` | `design_system/s04_d…` "STATE 2: LOADING SKELETON" | same | **Refactor in place** | Input `className`. Keep. Target skeletons are `surface-container` blocks in the card's own shape. |
| `google-auth-button/*` (in `features/auth/components`) | `design_system/login_desktop` "Continue with Google" | same | **Refactor in place** | Keep `GoogleIdentityService` entirely. Restyle to the secondary button spec: `min-h-[48px]`, `rounded-md`, `surface-container-lowest`, `border-outline-variant`, Google 4-colour SVG. |

### 4.2 Shared / composite (layout & shell)

| Current file(s) | Target reference | Final target | Action | API & behavior notes |
| :--- | :--- | :--- | :--- | :--- |
| `core/layout/navbar/navbar.ts|html|scss` (+ `profile-dropdown/*`) | `design_system/signature_homepage_beyond_the_game` header; `s04_d_cities_directory_desktop` header; mobile: `s04_m_cities_directory_mobile` | same | **Refactor in place** | Keep: `links` nav model (`shared/models/nav.types.ts`: `type: 'link' \| 'dropdown'`, `icon`, `key`, `items`), `authState()` switch (`authenticated`/`unauthenticated`/`unverified`), `isDesktop()`, `isCollapsed`, `closeMenu()`, `theme.toggle()`, `language.setLocale()`, `logout()`, `homeUrl/signInUrl/signUpUrl/accountUrl/tripsUrl` from `NavigationService`. Replace markup: `h-20`, `max-w-[1440px] px-6 lg:px-12`, wordmark → `app-logo`, pill language switcher (`EN/FR/AR` segmented, not `mat-menu`), single `contrast` theme button, `Log in` text link + green `Create account` button, `lg:` breakpoint, drop the `md:flex` auth row. **Decide** whether the `mat-menu` language picker survives (prototype uses a segmented pill). |
| `navbar` mobile menu | *(no prototype for the expanded drawer — the mobile header's `menu` button is a dead `onclick`)* | `design_system/s04_m_cities_directory_mobile` header only | same | **Refactor in place** | Keep the existing collapse logic and `aria-expanded`; restyle the drawer with `surface-container-lowest`, 48px rows, `rounded-lg`. **Gap:** target drawer design does not exist; needs a design decision (§7.5). |
| `footer/footer.ts|html|scss` | `design_system/signature_homepage…` "Shared Premium Footer"; identical block in all `design_system/s*_d_*` files | same | **Replace** | Current: 2-column (`md:grid-cols-[1fr_auto]`) brand + inline links. Target: `grid-cols-1 md:grid-cols-4 gap-8`, columns **Explore / Account / Legal**, `py-12`, `surface-container-low`, `border-t`. Keep `links`, `copyrightYear`, `copyrightHolder` inputs/logic and Transloco keys; add two more link groups (needs new i18n keys). |
| `core/layout/navigation-bar/*` | *(no prototype)* | — | **Deprecate/Remove** | Global route-transition progress bar (`.navigation-bar`, football glyph). Not part of the target shell. Remove from `app.html` and delete the folder + service binding. |
| `core/layout/auth-layout/banner/banner.ts|html|scss` | `design_system/s39_session_check_guard_states_*` | `features/auth/…` or keep | **Refactor in place** | "unverified session" alert with retry. Target has no sticky banner; it presents the state as a card (`s39`). Recommend moving the retry affordance into `session-check` and deleting the banner. |
| `core/layout/auth-layout/splash/splash.ts|html|scss` | `design_system/s39_session_check_guard_states_desktop` ("Loading session") | same | **Refactor in place** | Full-screen spinner while `authState() === 'initializing'`. Replace `border-primary`/`text-primary` with token classes and a brand-crest spinner; ensure `role="status"` + accessible label. |
| `core/layout/auth-layout/auth-layout.ts|html|scss` | `design_system/login_desktop`, `register_desktop`, `login_mobile`, `register_mobile`, `login_arabic_rtl` | same | **Refactor in place** | Keep `<app-auth-gate>` wrapper and `<router-outlet>`; replace the shell with the 50/50 split: left `px-6 py-8 sm:px-12 lg:px-16 xl:px-24` + header (logo, EN/FR/AR pill, theme toggle) + `max-w-md` centered form + legal footer; right `hidden lg:block p-4` framed `rounded-xl` stadium image with `from-dark-surface` gradient, zellige SVG, `display-lg` editorial line. **Note:** target hero copy is `dark-on-surface` on a `bg-stadium-midnight` frame regardless of theme. |
| `auth-layout.global.scss`, `auth-layout/banner`, `session-banner.ts` | — | — | **Deprecate/Remove** | `auth-layout.global.scss` is 6 lines containing an empty `.session-banner {}`; `session-banner.ts` has no template/usage. Delete after the shell is rebuilt. |
| `app.html` / `app.ts` | `design_system/*_d_*` shells | same | **Refactor in place** | Current: `div[dir]` → `app-navbar` + `app-navigation-bar` + `app-splash` + `app-banner` + `main.w-full.flex-1.bg-[var(--atlas-bg)]` with `app-toast-container` + `router-outlet`, then `app-footer`; plus a hard-coded "shut down by authorities" branch (`!down`) that has **no i18n key and no design**. Keep the `down` guard but route it through `empty-message`/error page. Remove `app-navigation-bar` and `app-banner` from the shell. Keep `[dir]="language.dir()"` — it is the RTL foundation. |

### 4.3 Feature / domain components

| Current file(s) | Target reference | Final target | Action | API & behavior notes |
| :--- | :--- | :--- | :--- | :--- |
| `features/cities/components/city-card/city-card.ts|html|scss` | `design_system/s04_d_cities_directory_desktop` (city card); `s04_m_cities_directory_mobile` | same | **Replace** | Input `city` (`cities/city.model.ts`). Target card: `a` wrapper → media `h-56` with `stadium-midnight` scrim + `mono-sm` match-count pill, `p-6` body with `headline-sm` name + stadium, `border-t` footer "Explore city" + `arrow_forward`. Current card markup is text/border only. **Preserve** the router link target built by the parent (`APP_ROUTES.cityDetail`). |
| `features/cities/components/grid-placeholder/*` | `s04_d…` skeleton state | same | **Replace** | Replace with `app-placeholder`-based skeletons matching the new card anatomy (3 cards, `h-56` media block). |
| `features/matches/components/match-card/match-card.ts|html|scss` | `design_system/s06_d_match_center_desktop`, `s07_d_match_experience_desktop`, `signature_homepage…` match preview | same | **Replace** | Input `match` (`matches/models/match.model.ts`, `team.model.ts`, `player.model.ts`). Target anatomy: `label-sm` "Group Stage" + status pill (`mono-sm`, `primary-container`), two team rows with `title-md` + tabular score, `border-t` footer city + kickoff. Keep the flags (`public/assets/flags/svg/*.svg`) — the prototypes use text placeholders, the app has real flag assets. |
| `features/catalog/catalog.ts|html` + `features/explore/{hotels,places,transport}` + `features/restaurants/restaurants.ts|html` | `design_system/s15_unified_catalog`, `s08_restaurants_directory`, `s10_hotels_directory`, `s12_places_directory`, `s14_transport_directory`, `s09/s11/s13_*_detail_concept` | same | **Refactor in place** | `catalog.ts` is a single component switched by `data: { category }` in `app.routes.ts`; `restaurants.ts` is a near-duplicate. Target unifies them as one "catalog" language with filter chips + 3-col cards. **Preserve** `search(page)`, `cities()`, `result()` (`PageResponse`), pagination, and the `@switch (category)` branches for hotel/place/transport fields. Consolidate the restaurants duplicate into the catalog component (keeps `ROUTE_PATTERNS.restaurants` working via route `data`). |
| `features/cities/pages/cities/cities.*` | `s04_d/_m_cities_directory_*` | same | **Refactor in place** | Keep `cities()`, `hasCities()`, loading/error branches. Replace header with editorial eyebrow + `headline-lg` + deck; grid → 3-col; swap `app-grid-placeholder` for the new skeleton; add empty and error states (currently only loaded/skeleton). |
| `features/cities/pages/city-detail/city-detail.*` | `design_system/s05_d_city_experience_desktop`, `s05_m_city_experience_mobile` | same | **Refactor in place** | Keep data loading (`cities.service.ts`). Target adds a hero image band, 12-col editorial layout, and sub-sections for stadium / matches / stays / dining. |
| `features/matches/pages/matches/matches.*` | `s06_d_match_center_desktop`, `s06_m_*` | same | **Refactor in place** | Keep everything logic-side: `filterForm`, `filters()`, `onCityChange`, `clearFilters()`, `dateRangeInvalid()`, `retry`, `pageResponse()`, `goToPage()`, skeleton list, `app-error-message`, `app-empty-message`. Change: filter bar → chip row (`C17–C18`) / compact selects (`C06`), grid `grid-cols-1 md:grid-cols-3`, headline block. **Keep `min-h-11` on controls** for a11y. |
| `features/matches/pages/match-detail/match-detail.ts|html` | `s07_d_*` | same | **Refactor in place** | Keep route param + service. Restyle. |
| `features/trips/pages/trips/trips.*` | `s16_d_my_trips_list_desktop`, `s16_m_my_trips_list_mobile`, `s17_d/s17_m_trip_detail_itinerary`, `s18_create_trip_form_desktop`, `s19_*_mobile`, `s20_edit_trip_form_desktop`, `s21_add_itinerary_item_form_desktop`, `s22/s23_delete_trip_confirmation_*` | same | **Replace (markup only)** | **Highest-risk page.** `trips.html` is 40 lines of raw, unstyled markup: `rounded border p-2 text-black`, `bg-green-700`, `ngModel` inside single-line forms, `↑`/`↓` text buttons, `<details>` editing. It ignores every token. The TS (`trips.service.ts`) holds all behavior: `load()`, `create()`, `open()`, `updateTrip()`, `deleteTrip()`, `addNote()`, `addCatalogItem()`, `loadChoices()`, `moveItem()`, `removeItem()`, `saveItem()`, plus `busy/loading/choicesLoading` guards and pagination. **Preserve the entire component class and form control names**; rewrite the template into: trip cards grid (`s16`), detail timeline with day groups (`s17`), create/edit forms (`s18`–`s20`), item form (`s21`), and route delete through `ConfirmDialogue` (`s22`/`s23`). Also migrate `ngModel` → reactive forms **only if** it can be done without changing the service contract; otherwise keep `ngModel` and just restyle. |
| `features/account/account.*` + `components/{change-email,change-password,delete-account,two-factor-settings}` + `form-styles.scss` | `s24_d/s24_m_account_profile`, `s25_profile_photo_upload_states`, `s26_change_email_states`, `s27_change_password_states`, `s28_two_factor_authentication_2fa`, `s29/s30_delete_account_*` | same | **Refactor in place** | Keep all `signal`s and methods: `avatarPreview`, `avatarBusy`, `avatarError`, `selectAvatar`, `uploadAvatar`, `removeAvatar`, `updateAccount`, `hasChanges`, `openModal`, `closeModal`, `modalState()`, `changeTheme`, `changeLanguage`, `changeDirection`, `canDeactivate()`, and the `@switch (modalState())` modal host. Target: `lg:grid-cols-12` with a 3-col sticky settings nav (`s24_d`) + 9-col sections; avatar uploader with dashed empty ring; "Account security" rows as a bordered list with per-row buttons; "Danger zone" separate card. The 2FA panel keeps `qrcode-generator`. |
| `features/auth/pages/login/login.*` | `design_system/login_desktop`, `login_mobile`, `login_arabic_rtl`, `validation_server_error_loading_states`, `auth_component_sheet` | same | **Refactor in place** | Keep `form` (email/password validators incl. `notBlank`), `state: LoginState`, `serverError()`, `login()`, `googleLogin()`, `updateFieldErrors()`, `emailErrorMessages`/`passwordErrorMessages` from `form-error-messages.ts`, `registerUrl`. Replace markup: eyebrow "WELCOME BACK", `headline-lg` "Back to the match.", labelled inputs with icons, `or` divider, Google secondary, "New to AtlasMatch? Create an account". Add **"Forgot password"**? — the prototype has **no** such link; do not invent it (`s05` covers only validation/loading). |
| `features/auth/pages/register/register.*` | `design_system/register_desktop`, `register_mobile` | same | **Refactor in place** | Keep `form` (email, displayName, password, `termsAccepted`), `register()`, `registerWithGoogle()`, `clearServerFeedback()`, `serverError()`. Add the terms checkbox with legal links (already present), `body-sm` hints ("Minimum 3 characters." / "Minimum 8 characters."), `aria-describedby`. Keep the Google-terms gate text. |
| `features/auth/pages/session-check/session-check.*` | `design_system/s39_session_check_guard_states_desktop`, `s40_*_mobile` | same | **Refactor in place** | Three states (`unverified` retry / `authenticated` continue / `unauthenticated` sign-in) mirror the prototype's three cards. Keep `authRetry.retry()`, `retrying()`, `retryFailed()`, `continue()`, `signIn()`. Restyle cards to `rounded-xl`, `surface-container-lowest`, `headline-sm`. |
| `features/auth/pages/auth-gate.ts`, `already-signed-in.ts` | *(no prototype)* | same | **Keep as-is** | Logic-only wrappers; restyle nothing. |
| `errors/pages/not-found/not-found.*` | `design_system/404_offside_desktop_light`, `404_offside_desktop_dark`, `404_offside_mobile_*`, `404_offside_arabic_rtl`, `404_experimental_route_concept` | same | **Replace** | Current is 5 lines of unstyled text (`not-found.scss` is empty). Target "Offside" 404: centred `headline-lg`, brand rules, mock URL in `mono-sm`, two CTAs, zellige motif. Keep the `homeUrl` link. Decide between `404_offside_*` and `404_experimental_route_concept` (§7.5). |
| `errors/pages/forbidden/forbidden.*` | `design_system/s37_system_error_pages_desktop`, `s38_*_mobile` | same | **Replace** | Same pattern as 404; `forbidden.scss` is currently empty. |
| `features/legal/legal-document/*` + `legal/content/{terms,privacy}/{en,fr,ar}.html` | `design_system/s35_terms_of_service`, `s36_privacy_policy` | same | **Refactor in place** | Keep the content-loading mechanism (`/legal-content` asset output configured in `angular.json`, `legal-document.metadata.ts`). Target adds a 12-col layout with a sticky "on this page" nav (`lg:grid-cols-12`) and `prose`-style body. Do not move the legal HTML into templates. |
| `features/community/pages/community/*` | `design_system/s33_community_hub_concept`, `s34_matchday_fan_chat_concept` | same | **Refactor in place (placeholder)** | Target is explicitly labelled "concept". Keep the route and replace the page with a designed "Coming soon" state using `empty-message`. Nav already shows a `Soon` pill in the design. |
| `features/admin/pages/admin/*` | `design_system/s32_admin_console_concept` | same | **Refactor in place (concept)** | Guarded by `authGuard, roleGuard` with `data: { roles: ['ADMIN'] }`; keep. Target is a concept dashboard (4 KPI cards + tables). Style the existing content; do not build data features. |
| `features/restaurants/restaurants.ts|html` (+ `.spec.ts`) | `s08_restaurants_directory` | merge into catalog | **Deprecate/Remove** | Duplicate of catalog with a different route component. Keep `ROUTE_PATTERNS.restaurants` but render `Catalog` with `data: { category: 'restaurants' }`. |
| `features/home/pages/home/home.*` | `design_system/signature_homepage_beyond_the_game`, `s01_m_signature_homepage_mobile`, `r01_homepage_arabic_rtl` | same | **Replace** | Currently a stub: `home.html` is a single `<div class="hero__visual zellige-bg">`, `home.ts` has `isLoading = true; theme = 'dark';` and both `CityCard`/`MatchCard` imports commented out. Build the 6-section page: cinematic hero + host-city ribbon, 12-col featured cities (7/5), match-center preview (3 cards), local-discovery split, trip-planner preview with itinerary rows, atlas-forest closing CTA. Wire real data via `cities.service.ts` / `matches.service.ts` or keep as static links with i18n copy (decide — §7.5). |
| `features/explore/explore-placeholder.html` | — | — | **Deprecate/Remove** | Unreferenced in `app.routes.ts`. |
| `features/account/components/form-styles.scss` | `s26`/`s27` | same | **Refactor in place** | Shared form styles; retarget to `--am-*` and the new control recipe. |

---

## 5. Page & Layout Migration

### 5.1 App shell

```
CURRENT (app.html)                      TARGET
┌────────────────────────────┐          ┌────────────────────────────┐
│ app-navbar            (h-16)│          │ sticky header        (h-20)│
│ app-navigation-bar (progress)│          │  crest+AtlasMatch | nav    │
│ app-splash (overlay)         │          │  EN/FR/AR pill | contrast  │
│ app-banner (unverified alert)│          │  Log in | Create account   │
├────────────────────────────┤          ├────────────────────────────┤
│ main  (max-w from pages)    │          │ main                       │
│  app-toast-container        │          │  max-w-[1440px]            │
│  router-outlet              │          │  px-6 lg:px-12  py-12      │
├────────────────────────────┤          │  sections py-16 lg:py-20   │
│ app-footer (2-col, inline)  │          ├────────────────────────────┤
└────────────────────────────┘          │ footer 4-col, py-12        │
                                        └────────────────────────────┘
```

- `navigation-bar` (football progress bar), `banner`, and the `!down` "shut down by authorities" block have no place in the target shell.
- `app-splash` becomes a route-level loading card (`s39`), not a global fixed overlay, **or** stays an overlay with the new spinner — decide (§7.5), but it must not block the sticky header.
- The root `[dir]="language.dir()"` stays on the outermost element so RTL flows through the new shell unchanged.

### 5.2 Navigation

| Item | Current | Target |
| :--- | :--- | :--- |
| Desktop breakpoint | `isDesktop()` via `BreakpointObserver('(min-width: 1286px)')` | `lg` (1024px); delete the observer or reduce it to 1024 |
| Link styling | `px-3 py-2 text-sm font-bold` + Material icon per link, active = `bg-accent/10 text-accent` | text-only `label-md`, active = `text-primary + border-b-2 border-primary`; icons disappear from the top-level nav and appear only inside the Explore dropdown |
| Explore | `dropdown` link type rendered by `app-dropdown` | same pattern, restyled (`w-56`, `rounded-lg`, icon + label rows) |
| Community | normal link | link + `Soon` pill |
| Language | `mat-menu` opened from a `language` icon button | segmented `EN / FR / AR` pill (`rounded-full` container, active = `surface-container-lowest`) |
| Theme | `light_mode`/`dark_mode` icon | single `contrast` icon button |
| Auth CTAs | `btn primary nav-link` (Sign in) + `nav-link secondary` (Sign up), both with icons | `Log in` ghost text button + `Create account` filled primary, no icons |
| Mobile header | `h-16`, logo, language, theme, burger; expanded drawer with 2-col grid | `h-16`, logo, theme `w-10 h-10`, `menu` `w-10 h-10`; drawer design missing |

### 5.3 Routing

`frontend/src/app/app-routes.ts` route patterns **all already match the target's URLs**: `/`, `/login`, `/register`, `/matches`, `/matches/:matchId`, `/cities`, `/cities/:cityId`, `/trips`, `/community`, `/explore/{places,hotels,restaurants,transport}`, `/account`, `/admin`, `/legal/{terms,privacy}`, `/session-check`, `/forbidden`.

Gaps vs the target's links:
- Target hero/CTAs link to `/explore/hotels` etc. — covered.
- Target has **no** `/catalog` link; `app.routes.ts` has `{ path: 'catalog', component: Catalog }` (untitled, unlinked). Keep as an alias or remove.
- `app.routes.ts` has `{ path: 'restaurants', redirectTo: ROUTE_PATTERNS.restaurants }` — a redirect to `/explore/restaurants`; fine.
- **Route bug to fix while in this file:** `canActivate: [authGuard].filter(a => !a)` on `ROUTE_PATTERNS.account` evaluates to `[]`, i.e. the account page is **unprotected**. Intent was almost certainly `canActivate: [authGuard]`. Flag for the owner (§7.7) — it is a security-relevant finding, not a styling one.
- Detail routes `/cities/:cityId` and `/matches/:matchId` have no dedicated desktop prototypes beyond `s05`/`s07` (concept-level).
- Restaurant/hotel/place **detail** pages exist only as "concept" files (`s09`, `s11`, `s13`) and have **no routes**.

### 5.4 Responsive behavior changes

| Viewport | Current | Target |
| :--- | :--- | :--- |
| `< 640` (mobile) | `px-4`, headings `text-4xl` fixed, cities 1-col, matches **2-col** (cramped cards), auth single column, footer stacked | `px-6`, headings swap to `*-mobile` tokens, cities 1-col, matches 1-col, auth single column with `48px` targets, footer stacked |
| `640–767` | `sm:px-6`, cities 1-col, matches 2-col | catalog/cards 2-col |
| `768–1023` (tablet) | nav collapses below 1286px; auth split already active until `max-md` | header mobile/compact (`lg:hidden`), content 2-col, auth still single column until `lg` |
| `1024–1279` | desktop nav hidden until 1286px (awkward dead zone 1024–1285) | full desktop header, cities 3-col, account 12-col |
| `≥ 1280` | `max-w-7xl` (1280) caps content | `max-w-[1440px]`, hero `min-h-[640px]` |
| Auth aside | visible at `md`+ (`max-md:hidden`), `min-h-[34rem]` | hidden below `lg`, framed `rounded-xl` image `min-h-[720px]` with `p-4` gutter |

---

## 6. Phased Implementation Roadmap

Each phase must end with a green `npm run build` and a manual smoke pass on `/`, `/login`, `/register`, `/cities`, `/matches`.

### Phase 1 — Foundations (tokens, fonts, assets, config)

1. Decide §0.2 (Space Grotesk vs Playfair) and record it in this file.
2. Update `frontend/src/styles.scss`:
   - replace all `--am-*` values with §3.2/§3.3;
   - add `--am-surface-dim`, `--am-surface-bright`, `--am-inverse-*` (dark), `--am-secondary*` (dark), `--am-radius-lg` `16px`, `--am-radius-xl` `24px`, `--duration-surface`, `--ease-surface`;
   - add fixed brand tokens (§3.1) and their `@theme` colors;
   - update `--am-font-*` to Space Grotesk / Inter / Red Hat Mono (Arabic unchanged: Cairo);
   - add `--font-heading`, `--font-label` if you keep `font-headline`/`font-label` parity with the prototypes;
   - keep the `@custom-variant dark` line, the Material M3 bridge, and the `[dir="rtl"]` letter-spacing override;
   - remove `.am-btn-google` (replaced by the button primitive) and narrow the blanket `min-height: 48px` media query (§3.7).
3. Update `frontend/src/index.html`: load Inter + Space Grotesk + Red Hat Mono + Cairo + Material Symbols Outlined; drop Roboto + Material Icons; fix the `favicon.svg` reference; set `lang`/`dir` defaults consistent with `LanguageService`.
4. Convert the legacy variable layer: replace all `--atlas-*` / `--border` / `--surface` / `--text` / `--primary` / `--accent` references in the 41 files per §3.4, and remove opacity modifiers on arbitrary vars.
5. Fix `ThemeService` so dark mode actually applies (§7.4).
6. Download/replace the 7 target images into `frontend/public/assets/images/` (cities + discovery + auth aside) and extract the zellige motif SVG.
7. Delete `.am-*` typography utilities **or** re-point them to the new scale (choose one; do not keep both drift-prone layers).

**Exit criteria:** no `--atlas-` or `var(--border)` references remain; both themes render correct surfaces/text; `npm run build` passes; every page keeps its current layout but with new colours/fonts.

### Phase 2 — Core UI primitives

1. `text-field` (icon slot, password toggle, hint, error row) — update all 5 call sites in the same commit to drop the long `className` strings.
2. Button recipe: introduce one of `.am-btn`, `app-button`, or a `@utility` set for `primary` / `secondary` / `ghost` / `destructive`; replace the undefined `.btn` / `.btn.primary` / `.btn.secondary` / `.btn.danger` usages in `login.html`, `register.html`, `account.html`, `confirm-dialogue.html`, `session-check.html`.
3. `empty-message` and `error-message` replacement (with the `s04` panel anatomy) — `matches.html` is the first consumer.
4. `placeholder` skeleton variants matching card anatomy.
5. `toast`, `modal`, `confirm-dialogue`, `dropdown`, `avatar`, `app-logo`.
6. Alert/notice primitive for `error-container` banners (login/register server errors, unverified session).

**Exit criteria:** no raw `rounded border p-2` or `bg-green-700` left in feature templates; every interactive element has the standard focus ring; all primitives documented in code with their inputs.

### Phase 3 — Navigation & app shell

1. Rebuild `navbar` (80px, 1440 container, segmented language pill, `contrast` toggle, text/primary CTAs, `lg` breakpoint) keeping all signals and the `links` model.
2. Rebuild `footer` as 4 columns (new i18n keys for Explore/Account/Legal group labels).
3. Rebuild `auth-layout` as the 50/50 split with framed aside.
4. Update `app.html`: remove `app-navigation-bar`, `app-banner`, restyle `main`, keep `app-splash` temporarily; delete `navigation-bar/` and `banner/` folders.
5. Mobile drawer restyle (pending §7.5 answer).

**Exit criteria:** shell matches the prototypes at 390/768/1024/1440; keyboard traversal of header works; RTL flips the header correctly.

### Phase 4 — Feature views & pages (dependency/risk order)

1. **Home** (`home.*`) — highest visibility, currently a stub. Depends on card + shell.
2. **Cities** (`cities.*`, `city-card`, `grid-placeholder`) then **city detail** (`s05`).
3. **Matches** (`matches.*`, `match-card`) then **match detail** (`s07`).
4. **Catalogs**: merge `restaurants` into `catalog`, restyle `hotels/places/transport` (`s08`–`s15`).
5. **Trips** (`trips.*`) — biggest rewrite; do it after primitives are stable so forms can be composed from them.
6. **Account** (`account.*` + 4 modals + 2FA) — `s24`–`s31`.
7. **Auth** (`login`, `register`, `session-check`, `google-auth-button`) — `s01`…`s05`, `login_*`/`register_*`, `s39`/`s40`.
8. **Errors** (`not-found`, `forbidden`) and **legal** (`s35`/`s36`).
9. **Concepts**: `community` (`s33`/`s34`) and `admin` (`s32`) — placeholder-quality only.

**Exit criteria per page:** loaded / loading / empty / error states all present and styled; i18n keys for every string in en/fr/ar; RTL verified; no hard-coded colours.

### Phase 5 — Cleanup & deprecation

1. Delete `frontend/src/app/core/layout/navigation-bar/`, `auth-layout/banner/`, `auth-layout/session-banner.ts`, `auth-layout.global.scss`.
2. Delete `features/explore/explore-placeholder.html`, `shared/components/empty-message/.ts`, and the now-merged `features/restaurants/`.
3. Remove leftover legacy CSS from `styles.scss` (`.am-form-alert-error` if superseded, any `--atlas-*` shim).
4. Remove dead Tailwind `nav-md:` classes and duplicate `nav-md:px-*`.
5. Delete `/catalog` route or keep it as a documented alias.
6. Remove `frontend/designs/` (or archive outside the build tree) once visual QA signs off. Add it to `.gitignore` if archived in-repo.
7. Purge the stale `frontend/dist/` artifact so the old `--atlas-*` CSS cannot be mistaken for source.
8. Final i18n sweep: no orphan keys, no missing keys in `ar.json`.

---

## 7. Risks, Gaps & Open Questions

### 7.1 Two contradictory design systems in the target folder
`design_system/atlasmatch_design_system.md` describes `#0D150B` stadium-green dark surfaces while its own YAML block and all its prototypes use `#040511`; `frontend/designs/light_mode.md`/`dark_mode.md`/`typography.md` describe the `auth_system` values (`#006E05`, Playfair, Alata). **Decide §0.2 before writing any token.** This is the top risk in the whole migration.

### 7.2 The app currently has no working legacy token layer
41 files reference 37 distinct `--atlas-*` variables; none is defined in `frontend/src`. Several were never defined. Nothing renders correctly until Phase 1 step 4 is done. Any page-by-page work started before this will be redone.

### 7.3 Fonts are not loaded, and three generations are in play
`index.html` loads Roboto + Material Icons. `styles.scss` asks for Playfair/Alata/Cairo/Spline Sans Mono. The stale `frontend/dist/.../styles-QSJP3OBD.css` shows DM Sans/Barlow Condensed/Audiowide. Templates hard-code `font-['Audiowide']` (`navbar.html`, `footer.html`, `auth-layout.html`). Target wants Space Grotesk/Inter/Red Hat Mono. **Every one of these must be reconciled or headings will render as fallback serif.** The target is not clean either: 7 of its 67 `design_system` prototypes load `Commissioner`/`Red Hat Display` instead of the `Inter`/`Space Grotesk` their config declares (§2.2), so those screenshots are themselves in fallback fonts. Also note `frontend/designs/typography.md` and `auth_system/atlasmatch_typography_latin_arabic.md` are byte-identical in content but conflict with the prototypes.

### 7.4 Theme toggle is broken
`frontend/src/app/core/services/theme.service.ts`:
- `apply()` **removes** `data-theme` for dark and sets `data-theme="light"` for light;
- `styles.scss` selects dark via `:root.dark, [data-theme="dark"]` and light via `:root, [data-theme="light"]`.

Because `.dark` is never added and `data-theme="dark"` is never set, dark preference falls through to the `:root` **light** block. The favicon-free default in `readSavedPreference()` is `'dark'`, so first-run users see light tokens. The prototypes toggle `.dark` on `<html>`. **Fix:** in `ThemeService.apply()`, `classList.toggle('dark', preference === 'dark')`; keep `data-theme` for compatibility (the `@custom-variant dark` already supports both).

### 7.5 Missing / non-existent target designs
- **Mobile nav drawer** — the `menu` button in every `s*_m_*` prototype is a dead `onclick`; no expanded state exists.
- **Auth "forgot password" / reset flow** — absent from all 77 prototypes (login/register only).
- **404 variant choice** — `404_offside_*` (6 files) vs `404_experimental_route_concept` (1 file) are different concepts.
- **Community / admin / catalog detail pages** are explicitly "concept" files (`s09`, `s11`, `s13`, `s32`, `s33`, `s34`).
- **Home page data contract** — the prototype fakes matches as "To be decided / Kickoff TBD" and trips as a static "Casablanca Matchweek". Decide whether home consumes live services or is a marketing page.
- **Splash / session-check presentation** — overlay vs card.
- **Language switcher** — segmented pill (design) vs `mat-menu` (current, i18n-aware). Pick one; the pill needs a visible active state and `aria-current`.

### 7.6 Missing states in the target
| Area | Missing / weak in `frontend/designs` |
| :--- | :--- |
| Validation success | No "valid field" visual exists, yet `text-field.scss` styles `.text-field--valid` with `--atlas-border-success` (a variable that was never defined). Decide: keep success styling (needs a green token, e.g. `--am-success`) or drop it. |
| Disabled | Auth buttons have no disabled visual except the `disabled` attribute in the loading snippet; no `disabled` spec for inputs, selects, checkboxes, pagination. |
| Lists | Pagination exists only in the old app; `s04`/`s06`/`s16` show no paginator design. |
| Tables | Only a single "C21 · Table Row" specimen; no header/sort/empty/row-action spec. |
| Toasts | No toast component in any prototype; current toast styling uses undefined tokens. |
| Form-level server error | `validation_server_error_loading_states` covers it, but only inside auth. |
| Avatar upload errors | `s25` shows upload states but no error/size/type-rejection state. |
| Search / no-results | Catalog prototypes lack a "no results for filters" state (current app has `matchesPage.emptyFiltered`). |
| 2FA | `s28` shows enrolment; no recovery-code entry state. |
| Skeleton counts | `s04` shows 3 skeletons for 6 cards; `s06` shows none. |

### 7.7 Accessibility considerations
- **48px touch targets**: the target uses 40–44px in app chrome and 48px in auth. The current blanket `min-height: 48px` in `styles.scss` §8 applies to *all* buttons/`a[role=button]` under 768px and will visually break the compact header. Narrow it deliberately rather than dropping it.
- **Error communication**: prototypes pair `error-container` fills with `on-error-container` text **and** an `error` icon. Preserve both; never signal validation state by border colour alone (`text-field` currently does exactly that via `.text-field--invalid`).
- **`aria-expanded` in prototypes is hard-coded `"false"`** (`signature_homepage…` Explore trigger). The current `app-dropdown` already manages it — keep the logic, do not copy the markup.
- **Focus visibility**: every prototype interactive element has `focus-visible:ring-2 ring-primary` (or `ring-offset-2`), except some mobile header buttons. The app must add focus rings where the prototype omitted them (mobile theme/menu buttons, chip rows).
- **Icon-only controls**: `aria-label` present in prototypes for theme/language/password toggles — keep and localize.
- **Heading order**: target pages use `h1` (page title) → `h2` (section) → `h3` (card). `city-card.html` and `match-card.html` currently emit their own headings; ensure exactly one `h1` per page.
- **RTL**: target provides `login_arabic_rtl`, `r01`–`r06`, `404_offside_arabic_rtl` but **no dark-mode Arabic screens** and no mobile Arabic screens. The existing global `[dir="rtl"] * { letter-spacing: 0 !important; text-transform: none !important; }` must survive Phase 1 — the target's `label-sm` uses `uppercase` + `tracking-[0.8px]`, both of which are wrong for Arabic.
- **Contrast**: verify `#F88B8E` on `#040511`, `#7F1418` container with `#FDE8E8` text, `#3DD68C` with `#042917`, and `sandstone #D8C7A8` on `midnight #040511` all clear 4.5:1 (the specs claim WCAG AA but the prototypes were not measured here).

### 7.8 Tightly coupled logic that must be decoupled from old markup
| Location | Coupling | Why it matters |
| :--- | :--- | :--- |
| `frontend/src/app/core/layout/navbar/navbar.html` | `links` array + `type: 'link' \| 'dropdown'` drives both desktop and mobile nav; icons are data-driven (`link.icon`) | Target removes icons from top-level nav → keep the data shape, ignore `icon` at the top level or move icons into dropdown items only. |
| `navbar.ts` | `BreakpointObserver('(min-width: 1286px)')` + `isCollapsed` signal | Changing the breakpoint to 1024 must also update `aria-expanded` and `closeMenu()`. |
| `login.html` / `register.html` / `account.html` | Long `[className]` strings passed into `app-text-field` | Styling lives in page templates; the moment the input markup changes, every caller must change. Introduce a `variant`/`icon` input in Phase 2. |
| `trips.html` | `[(ngModel)]` on plain inputs, `↑`/`↓` text buttons, `<details>` editing, all inline | The service contract (`trips.service.ts`) is clean; the template is throwaway. Rewrite markup, keep every method name and signal. |
| `catalog.html` | `@switch (category)` branches on entry fields (`stars`, `pricePerNight`, `mode`, `price`) | Restyling must keep these branches or hotel/place/transport cards lose their fields. |
| `account.html` | `modalState()` + `@switch` mounting `app-modal` with child components | Do not move modals to routes; keep the state machine. |
| `confirm-dialogue` | `config.typed` gating + `typedValue` form control | A purely visual restyle must not lose the typed-confirmation rule (used by delete-account/trip). |
| `styles.scss` × `components/**/*.scss` | 11 component stylesheets use `var(--atlas-*)` internally (`text-field`, `city-card`, `match-card`, `modal`, `dropdown`, `avatar`, `toast`, `legal-document`, `form-styles`, `home`, `city-detail`, `not-found`(empty), `forbidden`(empty)) | Each is a separate Phase 1 conversion; none can be skipped or the component will render with unset colours. |
| `app.routes.ts` account guard | `canActivate: [authGuard].filter(a => !a)` → `[]` | Not styling, but discovered here: `/account` is reachable while signed out. Needs owner confirmation before touching. |

### 7.9 Other observations
- **Remote-only imagery**: all target images are `lh3.googleusercontent.com/aida/...` (not versioned, not licensed for production).
- **Hard-coded English** in every prototype, while the app is Transloco-driven across `en`, `fr`, `ar` (+ a `dar` catalog). Each migrated string needs 3–4 keys.
- **`data-design-text-token` annotations** (`display-lg`, `label-md`, …) are inconsistent with the `-mobile` variants (`text-headline-lg-mobile lg:text-headline-lg`), so a naive token sweep will miss responsive pairs.
- **Nested `<label>` in `login.html`/`register.html`**: the `register` terms block wraps `app-text-field` (which itself renders `<label>`) inside a `<label>` — invalid nesting. Fix during Phase 4 auth work.
- **`footer.html` has broken bindings**: `class="'w-fit …'"` (quoted expression) and `[]="Footer navigation"` (empty attribute name). These are inert; fix while rebuilding the footer.
- **Three markdown specs are exact duplicates** (verified byte-identical): `frontend/designs/typography.md` ≡ `auth_system/atlasmatch_typography_latin_arabic.md`, `frontend/designs/light_mode.md` ≡ `auth_system/atlasmatch_light_mode_tokens_reference.md`, `frontend/designs/dark_mode.md` ≡ `auth_system/atlasmatch_dark_mode_tokens_reference.md`. Only `design_system/atlasmatch_design_system.md` and `auth_system/atlasmatch_design_system.md` actually differ. Keep one copy of each; the duplication is what made the two token sets look like one system.

---

## 8. Verification & QA Checklist

Run from `frontend/`.

### Every phase
- [ ] `npm run build` — must succeed with no new warnings; watch the `anyComponentStyle` 8 kB error budget.
- [ ] `npx tsc -p tsconfig.app.json --noEmit` — `strictTemplates` catches template/input regressions (this is the fastest signal after a component API change).
- [ ] `npx prettier --check "src/**/*.{ts,html,scss}"` — repo uses `frontend/.prettierrc`.
- [ ] No new `--atlas-` / `var(--border)` / `var(--text)` references: `grep -rn -- '--atlas-' src` returns nothing.
- [ ] No undefined custom properties: for each `var(--x)` in `src`, `--x:` exists in `src/styles.scss` (or a component stylesheet).

### Phase 1 (foundations)
- [ ] Toggle light/dark and confirm `--am-background` actually changes (proves §7.4 fixed).
- [ ] DevTools → Computed → `font-family` on `h1` resolves to Space Grotesk (not `serif`), body to Inter.
- [ ] No network request for `Roboto`, `Material Icons`, `Audiowide`, `DM Sans`, `Barlow Condensed`, `Playfair`, `Alata`.
- [ ] All seven target images load from `/assets/images/...` (no `lh3.googleusercontent.com` requests).
- [ ] Contrast spot-check: primary button, error banner, muted text, dark-mode nav links.

### Phase 2 (primitives)
- [ ] `text-field`: label association (`for`/`id`), `aria-invalid`, `aria-describedby` on hint and error, password toggle flips `aria-label` and `type`, 48px height, focus ring visible.
- [ ] Every `.btn` replacement has hover + focus-visible + disabled states.
- [ ] `app-modal`: Escape closes, backdrop click closes, focus is contained, `role="dialog"` + `aria-modal`.
- [ ] `app-dropdown`: arrow keys move, Escape closes, `aria-expanded` reflects state, focus returns to trigger.
- [ ] `confirm-dialogue`: typed-confirmation blocks confirm until the exact text matches.
- [ ] Skeletons use the same box model as the real cards (no layout jump on load).

### Phase 3 (shell)
- [ ] Header at 390 / 768 / 1023 / 1024 / 1440 px: nav collapses exactly at `lg`, no dead zone.
- [ ] Language pill changes locale and `dir`, without losing the current route (`LanguageService` behavior unchanged).
- [ ] Footer renders 4 columns ≥768 and stacks below; all links resolve to real routes.
- [ ] Auth layout: aside hidden <1024, 50/50 at ≥1024, form column `max-w-md` and vertically balanced.
- [ ] RTL: header/footer mirror; wordmark stays LTR; no letter-spacing on Arabic.

### Phase 4 (pages)
For each migrated page: `/`, `/cities`, `/cities/:id`, `/matches`, `/matches/:id`, `/explore/{hotels,places,restaurants,transport}`, `/trips`, `/account`, `/login`, `/register`, `/session-check`, `/legal/terms`, `/legal/privacy`, `/forbidden`, plus an unknown URL.
- [ ] Loaded, loading (skeleton), empty, and error+retry states all reachable and styled.
- [ ] Page matches its prototype at 390 and 1440 (side-by-side screenshot diff).
- [ ] Dark mode matches the corresponding `*_dark` prototype where one exists.
- [ ] Arabic (`?lang=ar` / language pill) matches `r01`–`r06` / `login_arabic_rtl` and does not clip.
- [ ] All strings come from Transloco; switching to `fr` and `ar` shows no raw keys.
- [ ] Existing tests still pass: `frontend/src/app/app.routes.spec.ts`, `features/cities/pages/city-detail/city-detail.spec.ts`, `features/catalog/catalog.spec.ts`, `features/trips/pages/trips/trips.spec.ts`, `features/account/account.spec.ts`, `features/restaurants/restaurants.spec.ts`, `core/auth/auth.service.spec.ts`, `core/services/{language,theme}.service.spec.ts`, `core/api/api.config.spec.ts`, `features/cities/cities.service.spec.ts`, `features/matches/matches.service.spec.ts`, `features/auth/pages/{auth-gate,already-signed-in,session-check}.spec.ts`, `features/auth/components/google-auth-button/google-identity.service.spec.ts` — run `npm test`.
- [ ] Business flows unaffected: login (password + Google), register + terms gate, session retry, avatar upload/remove, change email/password, 2FA enrolment, delete account (typed confirm), create/edit/delete trip, add/move/remove itinerary item, catalog search + pagination, match filters + date-range validation.

### Accessibility (at completion)
- [ ] Keyboard-only pass on header, filters, cards, modals, forms, triage the whole app: no focus traps, visible focus everywhere.
- [ ] Screen-reader smoke (VoiceOver/NVDA): one `h1` per page, landmarks (`header`/`nav`/`main`/`footer`), form errors announced (`role="alert"`), toasts announced.
- [ ] `aria-expanded` / `aria-controls` correct on nav dropdowns and profile menu.
- [ ] Touch targets ≥44px on mobile (48px on auth).
- [ ] `prefers-reduced-motion` honored: the target spec says motion must respect it; current app has no such guard — add one for the splash/spinner/toast animations.

### Visual sign-off
- [ ] Side-by-side vs `frontend/designs`: shell, home hero, city card, match card, trip card, account, auth, 404.
- [ ] No horizontal scroll at 320 / 390 / 768 / 1024 / 1440.
- [ ] No layout shift when fonts finish loading (`display=swap` + reserved sizes).
