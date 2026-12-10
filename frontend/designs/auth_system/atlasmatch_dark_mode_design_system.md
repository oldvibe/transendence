---
name: "AtlasMatch — Dark Mode Design System"
description: "Dedicated stadium-night dark-mode design system for AtlasMatch World Cup 2030, featuring deep turf surfaces, luminous pitch-green primaries, and WCAG AA accessible contrast."
---

# AtlasMatch Dark Mode Design System

## Overview

This dark-mode design system captures the **stadium-night** atmosphere of Moroccan football for AtlasMatch. Deep near-black turf surfaces (`#0D150B`) replace warm off-white grounds, layered with elevated dark containers (`#161E13`–`#242C21`) and luminous pitch-green primaries (`#4BE340` with `#003A01` text) so forms, buttons, and error banners remain crisp and readable at night.

## Colors

All surface, text, and interactive roles are tuned for dark-mode WCAG AA contrast without pure `#000000` halation:

- **Brand Accents:** `brand-green` (`#1EC21E`) and `brand-red` (`#FF3030`) for brand marks, floodlight indicators, and geometric zellige linework.
- **Primary Interactive:** `primary` (`#4BE340`) paired with `on-primary` (`#003A01`) for high-contrast primary submit buttons and inline links.
- **Stadium Surfaces:** `surface` (`#0D150B`) ground, `surface-container` (`#1A2217`) for inputs and secondary Google buttons, and `surface-container-high` (`#242C21`) for hover and active states.
- **Error States:** `error` (`#FFB4AB`) and `error-container` (`#93000A` with `#FFDAD6` text), always paired with explicit error icons.

```yaml
colors:
  brand-green: "#1EC21E"
  brand-red: "#FF3030"
  primary: "#4BE340"
  on-primary: "#003A01"
  primary-container: "#1EC21E"
  on-primary-container: "#004802"
  secondary: "#FFB4AB"
  on-secondary: "#690006"
  secondary-container: "#93000C"
  on-secondary-container: "#FFDAD6"
  error: "#FFB4AB"
  on-error: "#690005"
  error-container: "#93000A"
  on-error-container: "#FFDAD6"
  background: "#0D150B"
  on-background: "#DCE6D4"
  surface: "#0D150B"
  surface-container-lowest: "#081007"
  surface-container-low: "#161E13"
  surface-container: "#1A2217"
  surface-container-high: "#242C21"
  surface-container-highest: "#2E372B"
  on-surface: "#F2F6EE"
  on-surface-variant: "#BCCBB3"
  outline: "#86957F"
  outline-variant: "#2E372B"
  inverse-surface: "#FAF9F5"
  inverse-on-surface: "#161E13"
```

## Typography

**Playfair** provides editorial stature for the AtlasMatch wordmark and hero/page headings, **Alata** powers form labels, inputs, and buttons, and **Spline Sans Mono** is used for technical identifiers. Every level above `32px` includes a `-mobile` counterpart.

```yaml
typography:
  display-lg:
    fontFamily: "Playfair"
    fontSize: 48px
    fontWeight: 700
    lineHeight: 54px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Playfair"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Playfair"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Playfair"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Playfair"
    fontSize: 24px
    fontWeight: 600
    lineHeight: 30px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Alata"
    fontSize: 18px
    fontWeight: 400
    lineHeight: 26px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Alata"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Alata"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 21px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Alata"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Alata"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.4px
  label-sm:
    fontFamily: "Alata"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.5px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Desktop uses a 50/50 split-screen grid (`1280px+`) with a `420px`–`440px` form column on `surface` (`#0D150B`) paired with the Moroccan stadium night panel. Mobile (`390px`) collapses to a single column with a compact stadium header and `48px` minimum touch targets.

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

Dark-mode depth relies on **tonal surface stepping** (`#0D150B` -> `#1A2217` -> `#242C21`) and crisp `1px` `outline-variant` (`#2E372B`) borders rather than drop shadows. Focus states use a `2px` `primary` (`#4BE340`) border and soft focus ring.

## Shapes

```yaml
rounded:
  sm: 4px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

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

Sentence case for headings, labels, and buttons (`Sign in`, `Create account`, `Continue with Google`); concise, human error messages with explicit next steps; and multilingual support for English, French, and Arabic RTL.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Alert** → `@components/alert.html` — `alert-info`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Checkbox** → `@components/checkbox.html` — `checkbox-standard`, `checkbox-group`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
