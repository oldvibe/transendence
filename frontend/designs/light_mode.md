# AtlasMatch Light Mode — Design System & Implementation Reference

This document consolidates the **AtlasMatch Light Mode** design tokens, CSS custom properties for Angular, and light-mode authentication screens using the **exact same variable and token naming convention** as the Dark Mode system so both themes can be toggled seamlessly.

---

## 1. CSS Custom Properties (`:root` / `[data-theme="light"]`)

Drop these variables into your Angular global stylesheet (`styles.scss`) alongside the `:root.dark, [data-theme="dark"]` block from the Dark Mode reference. Every `--am-*` variable name matches 1-to-1:

```css
:root,
[data-theme="light"] {
  /* Brand Accents */
  --am-brand-green: #1ec21e;
  --am-brand-red: #ff3030;

  /* Primary Interactive */
  --am-primary: #006e05;
  --am-on-primary: #ffffff;
  --am-primary-container: #1ec21e;
  --am-on-primary-container: #004802;

  /* Secondary */
  --am-secondary: #bb0013;
  --am-on-secondary: #ffffff;
  --am-secondary-container: #ffdad6;
  --am-on-secondary-container: #690006;

  /* Warm Neutral Surfaces */
  --am-background: #faf9f5;
  --am-on-background: #161e13;
  --am-surface: #faf9f5;
  --am-surface-container-lowest: #ffffff;
  --am-surface-container-low: #f3f2ec;
  --am-surface-container: #eceae2;
  --am-surface-container-high: #e5e3da;
  --am-surface-container-highest: #dddad0;

  /* Text, Borders & Inverse */
  --am-on-surface: #161e13;
  --am-on-surface-variant: #454e41;
  --am-outline: #70786b;
  --am-outline-variant: #d5d3c9;
  --am-inverse-surface: #161e13;
  --am-inverse-on-surface: #faf9f5;

  /* Semantic Error */
  --am-error: #ba1a1a;
  --am-on-error: #ffffff;
  --am-error-container: #ffdad6;
  --am-on-error-container: #93000a;

  /* Typography */
  --am-font-display: "Playfair", serif;
  --am-font-body: "Alata", sans-serif;
  --am-font-mono: "Spline Sans Mono", monospace;

  /* Radii & Motion */
  --am-radius-sm: 4px;
  --am-radius-default: 10px;
  --am-radius-md: 12px;
  --am-duration-state: 120ms;
}
```

---

## 2. Token Compatibility Mapping (Light ↔ Dark)

Both themes share identical semantic role names (`primary`, `on-primary`, `surface`, `surface-container`, `on-surface`, `on-surface-variant`, `outline`, `outline-variant`, `error`, `error-container`, `on-error-container`). In the root dual-mode `tailwind.config.js`, light tokens use the `light-*` prefix (e.g., `bg-light-surface`, `text-light-on-surface`, `bg-light-primary`), while the standalone theme-agnostic CSS variables use `--am-*` so Angular components only reference one set of semantic names:

| Semantic Role | Light Mode (`[data-theme="light"]`) | Dark Mode (`[data-theme="dark"]`) | CSS Variable |
| :--- | :--- | :--- | :--- |
| **Primary** | `#006E05` (`#FFFFFF` text) | `#4BE340` (`#003A01` text) | `--am-primary` / `--am-on-primary` |
| **Surface** | `#FAF9F5` | `#0D150B` | `--am-surface` |
| **Surface Container Lowest** | `#FFFFFF` | `#081007` | `--am-surface-container-lowest` |
| **Surface Container Low** | `#F3F2EC` | `#161E13` | `--am-surface-container-low` |
| **Surface Container** | `#ECEAE2` | `#1A2217` | `--am-surface-container` |
| **Surface Container High** | `#E5E3DA` | `#242C21` | `--am-surface-container-high` |
| **On Surface** | `#161E13` | `#F2F6EE` | `--am-on-surface` |
| **On Surface Variant** | `#454E41` | `#BCCBB3` | `--am-on-surface-variant` |
| **Outline / Variant** | `#70786B` / `#D5D3C9` | `#86957F` / `#2E372B` | `--am-outline` / `--am-outline-variant` |
| **Error / Container** | `#BA1A1A` / `#FFDAD6` | `#FFB4AB` / `#93000A` | `--am-error` / `--am-error-container` |

---

## 3. Light-Mode Authentication Screens

| Screen | Viewport | Route | Notes |
| :--- | :--- | :--- | :--- |
| **Login — Desktop** | `1280×1024` | `/login` | Split-screen warm off-white form + illuminated stadium panel |
| **Register — Desktop** | `1280×1024` | `/register` | Exact fields (`email`, `displayName`, `password`, `terms`) + Google |
| **Login — Mobile** | `390×884` | `/login` | Single-column layout, compact stadium header, 48px touch targets |
| **Register — Mobile** | `390×884` | `/register` | Single-column layout with legal links (`/legal/terms`, `/legal/privacy`) |
| **Validation, Error & Loading States** | `1280×1151` | `/login`, `/register` | Field validation, server-error banner, loading & disabled buttons |
| **Login — Arabic RTL** | `1280×1024` | `/login?lang=ar` | Mirrored `dir="rtl"` split-screen layout with Cairo + Playfair |

---

## 4. Component Kit (Light Mode)

The light-mode Component Kit is stored in the root `components/` directory:
- **Buttons:** Primary (`#006E05` / `#FFFFFF`), loading spinner (zero layout shift), disabled, Google OAuth secondary (`#FFFFFF` with `#D5D3C9` border), and icon-only visibility toggle.
- **Inputs:** Labeled email, text, focused ring (`#006E05`), password with toggle, and accessible error state (`#BA1A1A`).
- **Checkbox:** Unchecked, checked, and error states for Terms & Privacy consent.
- **Alerts:** Form-level error banner (`#FFDAD6` container / `#93000A` text) with leading error icon.
- **Typography:** Playfair display/headlines paired with Alata body/labels.
