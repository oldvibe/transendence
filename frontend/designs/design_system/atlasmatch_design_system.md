---
name: "AtlasMatch"
description: "A modern, stadium-inspired authentication and fan-travel design system for AtlasMatch, pairing deep Moroccan night-pitch neutrals with vibrant matchday emerald and restrained crimson accents."
---

## Overview

AtlasMatch is a World Cup 2030 travel and football fan platform built for international visitors and Moroccan supporters discovering host cities, matches, stadiums, restaurants, hotels, and transport.

The design system balances **cinematic stadium energy** with **effortless, trustworthy utility**:
- **Light Mode (Daylight Hospitality):** Warm off-white surfaces, crisp high-contrast ink, and deep pitch-green primary actions.
- **Dark Mode (Night Matchday):** Deep stadium-green near-black surfaces (`#0D150B` to `#1A2217`), illuminated floodlight emerald (`#1EC21E` / `#4BE340`), and restrained zellige-inspired geometric line accents.
- **Multilingual Readiness:** Generous spacing and flexible containers accommodate English, longer French translations, and mirrored Arabic (`dir="rtl"`) layouts without clipping.

## Colors

The palette anchors on **Stadium Midnight** (`#040511`), **Atlas Forest** (`#102D24`), **Warm Ivory** (`#F7F5EF`), **Sandstone** (`#D8C7A8`), and **Moroccan Crimson** (`#C1272D`), paired with accessible **Light Primary** (`#366B0B`) and **Dark Primary** (`#3DD68C`) interactive roles.

- **Brand & Cultural Tokens:** `stadium-midnight` (`#040511`), `atlas-forest` (`#102D24`), `atlas-green` (`#1EC21E`), `moroccan-crimson` (`#C1272D`), `warm-ivory` (`#F7F5EF`), `sandstone` (`#D8C7A8`).
- **Light Mode:** Warm Ivory (`#F7F5EF`) editorial canvas with crisp forest-green (`#366B0B`) primary actions and deep ink (`#101A14`).
- **Dark Mode:** Stadium Midnight (`#040511`) and Dark Surface (`#17211C`) layers with luminous `#3DD68C` primary actions.

```yaml
colors:
  brand-green: "#1EC21E"
  brand-red: "#C1272D"
  stadium-midnight: "#040511"
  atlas-forest: "#102D24"
  moroccan-crimson: "#C1272D"
  warm-ivory: "#F7F5EF"
  sandstone: "#D8C7A8"
  light:
    primary: "#366B0B"
    on-primary: "#FFFFFF"
    primary-container: "#E2F2D5"
    on-primary-container: "#163300"
    secondary: "#102D24"
    on-secondary: "#FFFFFF"
    secondary-container: "#EBE6DA"
    on-secondary-container: "#102D24"
    error: "#C1272D"
    on-error: "#FFFFFF"
    error-container: "#FDE8E8"
    on-error-container: "#7F1418"
    background: "#F7F5EF"
    on-background: "#101A14"
    surface: "#F7F5EF"
    surface-dim: "#E5E1D6"
    surface-bright: "#FFFFFF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F1EEE6"
    surface-container: "#EBE7DD"
    surface-container-high: "#E3DFD3"
    surface-container-highest: "#D8C7A8"
    on-surface: "#101A14"
    on-surface-variant: "#445048"
    outline: "#6E7870"
    outline-variant: "#D4CFC2"
    inverse-surface: "#040511"
    inverse-on-surface: "#F7F5EF"
  dark:
    primary: "#3DD68C"
    on-primary: "#042917"
    primary-container: "#102D24"
    on-primary-container: "#B9F5D8"
    secondary: "#D8C7A8"
    on-secondary: "#1B160D"
    secondary-container: "#1E2B25"
    on-secondary-container: "#D8C7A8"
    error: "#F88B8E"
    on-error: "#54090C"
    error-container: "#7F1418"
    on-error-container: "#FDE8E8"
    background: "#040511"
    on-background: "#F2F4F0"
    surface: "#040511"
    surface-dim: "#040511"
    surface-bright: "#223029"
    surface-container-lowest: "#080B18"
    surface-container-low: "#0F1714"
    surface-container: "#17211C"
    surface-container-high: "#1E2B25"
    surface-container-highest: "#273730"
    on-surface: "#F2F4F0"
    on-surface-variant: "#B5C2BA"
    outline: "#7D8C83"
    outline-variant: "#2C3B34"
    inverse-surface: "#F7F5EF"
    inverse-on-surface: "#101A14"
```

## Typography

**Space Grotesk** drives the AtlasMatch wordmark and editorial headlines with distinctive architectural geometry, while **Inter** provides crisp, highly legible interface labels, match data, and body copy. **Red Hat Mono** supports tabular codes and routes. Arabic screens pair with **IBM Plex Sans Arabic**.

```yaml
typography:
  display-lg:
    fontFamily: "Space Grotesk"
    fontSize: 56px
    fontWeight: 700
    lineHeight: 62px
    letterSpacing: -1.2px
  display-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Space Grotesk"
    fontSize: 38px
    fontWeight: 700
    lineHeight: 44px
    letterSpacing: -0.6px
  headline-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.3px
  headline-sm:
    fontFamily: "Space Grotesk"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.2px
  title-md:
    fontFamily: "Space Grotesk"
    fontSize: 18px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: -0.1px
  body-lg:
    fontFamily: "Inter"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Inter"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Inter"
    fontSize: 13px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Inter"
    fontSize: 15px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0px
  label-md:
    fontFamily: "Inter"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Inter"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.8px
  mono-sm:
    fontFamily: "Red Hat Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Desktop authentication uses a **50/50 Split-Screen Grid** (`lg:grid-cols-2`), keeping the form centered within a `max-w-md` (`448px`) column with generous breathing room, while the right column frames the Moroccan stadium night visual. Mobile collapses to a clean single-column layout (`max-w-full`, `24px` outer padding) with `48px` minimum touch targets on all inputs and buttons.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 48px
  page-margin: 24px
```

## Elevation & Depth

AtlasMatch uses **tonal surface layering** paired with **crisp low-contrast outlines** (`1px solid outline-variant`) rather than heavy drop shadows. Interactive inputs sit on `surface-container-lowest` with clear `2px` focus rings in `primary`. Error banners use `error-container` fills paired with `on-error-container` text and icons so state is never communicated by color alone.

## Shapes

Controlled, modern corner radii balance precision with approachability: `12px` (`md`) for inputs and buttons, `16px` (`lg`) for alert banners and cards, and `24px` (`xl`) for framed editorial panels.

```yaml
rounded:
  sm: 6px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions are crisp and immediate. Focus rings, button hover fills, and password visibility toggles respond in `120ms`. Loading spinners rotate smoothly without shifting button dimensions or layout.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone:** Welcoming, practical, and grounded in football and Moroccan hospitality. Never hype-heavy or generic.
- **Capitalisation:** Sentence case for headings, form labels, and buttons (`Sign in`, `Create account`, `Continue with Google`); uppercase `label-sm` only for short eyebrows (`WELCOME BACK`, `CREATE YOUR ACCOUNT`).
- **Errors:** Human, concise, and actionable (e.g., `"Enter a valid email address."`, `"Password must be at least 8 characters."`, `"Incorrect email or password. Try again."`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Alert** → `@components/alert.html` — `alert-info`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Checkbox** → `@components/checkbox.html` — `checkbox-standard`, `checkbox-group`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
