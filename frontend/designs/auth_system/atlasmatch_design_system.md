---
name: "AtlasMatch — World Cup 2030 Fan & Travel Platform"
description: "Modern, trustworthy, stadium-inspired authentication and fan experience system for Morocco 2030 with accessible green primaries, warm neutral light surfaces, and deep stadium-night dark surfaces."
---

# AtlasMatch Design System

## Overview

AtlasMatch is a World Cup 2030 travel and football fan platform helping international visitors discover Moroccan host cities, matches, stadiums, restaurants, hotels, transport, and trip itineraries. The authentication experience is **modern, trustworthy, welcoming, and cinematic**—balancing crisp, practical form usability on warm neutral surfaces with atmospheric Moroccan stadium-night photography and restrained zellige-inspired geometric linework.

The visual language pairs a **high-contrast editorial display voice** for the AtlasMatch wordmark and hero headings with **clean, legible geometric sans-serif typography** for form labels, inputs, validation feedback, and multilingual (English, French, Arabic RTL) copy.

## Colors

The palette anchors on AtlasMatch's signature pitch green (`#1EC21E`) and restrained crimson accent (`#FF3030`), adapted into WCAG AA-compliant interactive and text roles:

- **Brand Accents:** `brand-green` (`#1EC21E`) and `brand-red` (`#FF3030`) are preserved for brand marks, floodlight highlights, and decorative geometric accents.
- **Accessible Primary:** `primary` (`#006E05` in light mode with `#FFFFFF` text; `#4BE340` in dark mode with `#003A01` text) ensures crisp button legibility without sacrificing pitch-green identity.
- **Warm Neutral Light Surfaces:** Warm off-white ground (`#FAF9F5`) paired with pure white form cards (`#FFFFFF`) and subtle warm-gray borders (`#D8D6CE`) keeps forms calm and readable.
- **Deep Stadium Dark Surfaces:** Deep stadium-night green-black (`#0D150B`) and layered dark turf containers (`#161E13`, `#1A2217`, `#242C21`) support atmospheric dark-mode and split-screen hero panels.
- **Semantic States:** Clear accessible red (`#BA1A1A` light / `#FFB4AB` dark) paired with soft error containers (`#FFDAD6` light / `#93000A` dark) and mandatory error icons—never relying on color alone.

```yaml
colors:
  brand-green: "#1EC21E"
  brand-red: "#FF3030"
  light:
    primary: "#006E05"
    on-primary: "#FFFFFF"
    primary-container: "#1EC21E"
    on-primary-container: "#004802"
    secondary: "#BB0013"
    on-secondary: "#FFFFFF"
    secondary-container: "#FFDAD6"
    on-secondary-container: "#690006"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FAF9F5"
    on-background: "#161E13"
    surface: "#FAF9F5"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F3F2EC"
    surface-container: "#ECEAE2"
    surface-container-high: "#E5E3DA"
    surface-container-highest: "#DDDAD0"
    on-surface: "#161E13"
    on-surface-variant: "#454E41"
    outline: "#70786B"
    outline-variant: "#D5D3C9"
    inverse-surface: "#161E13"
    inverse-on-surface: "#FAF9F5"
  dark:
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

A high-contrast pairing from Google Fonts: **Playfair** provides editorial stature for the AtlasMatch wordmark and hero/page headings, while **Alata** delivers clean geometric clarity for form labels, inputs, helper text, and buttons. **Spline Sans Mono** is reserved for technical/route identifiers in component documentation.

Every display and headline token above `32px` has a `-mobile` counterpart for `390px` viewports. Line heights sit near `1.1–1.2` for display/headings and `1.45–1.5` for body copy.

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
    fontSize: 11px
    fontWeight: 400
    lineHeight: 14px
    letterSpacing: 0.5px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Desktop authentication uses a balanced **50/50 split-screen grid** (`1280px+`): the left panel centers a readable form column (`max-w-[440px]`) on the warm light surface with generous breathing room, while the right panel showcases the illuminated Moroccan stadium photography with a dark gradient scrim, editorial copy, and subtle geometric zellige linework.

Mobile (`390px`) collapses to a **single-column layout** on the warm light surface with a compact stadium header accent or clean top bar, keeping the entire form visible without horizontal scrolling and maintaining `48px` minimum touch targets for all inputs and buttons.

All spacing derives from a **4px / 8px base rhythm**:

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

Hierarchy relies on **tonal surface layering and crisp 1px hairline borders** (`outline-variant`) rather than heavy drop shadows. Form inputs sit on `surface-container-lowest` (`#FFFFFF`) with `1px` `outline-variant` borders, stepping up to a `2px` `primary` focus ring on focus and `error` border + `error-container` tint on validation errors. Primary buttons use solid `primary` fills with subtle state-change transitions.

## Shapes

Modern, approachable, and structured: inputs and buttons use a crisp `10px`–`12px` radius (`DEFAULT: 10px`, `md: 12px`), checkboxes use `4px` (`sm`), and feature panels/cards use `16px`–`24px` (`lg`, `xl`).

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

Interactions are **crisp and immediate**, respecting `prefers-reduced-motion`. Button hover/focus/disabled transitions and input focus rings resolve in `120ms`. Loading spinners inside submit buttons use fixed-width containers (`w-5 h-5`) so button height and width never shift when transitioning between idle and loading states.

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

- **Tone of voice:** Warm, welcoming, confident, and practical. Speaks to international football fans traveling to Morocco without hype or buzzwords.
- **Capitalisation:** Sentence case for headings, descriptions, labels, and buttons (`Sign in`, `Create account`, `Continue with Google`); uppercase tracking only for short eyebrows (`WELCOME BACK`, `CREATE YOUR ACCOUNT`).
- **Action labels:** Direct verb phrases (`Sign in`, `Create account`, `Continue with Google`). Never generic `Submit` or `OK`.
- **Error copy:** Human, concise, and actionable (e.g., `Enter a valid email address.`, `Display name must be at least 3 characters.`, `Password must be at least 8 characters.`).
- **Multilingual & RTL:** Copy leaves room for longer French translations and mirrors cleanly in Arabic `dir="rtl"` layouts.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Alert** → `@components/alert.html` — `alert-info`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Checkbox** → `@components/checkbox.html` — `checkbox-standard`, `checkbox-group`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`
