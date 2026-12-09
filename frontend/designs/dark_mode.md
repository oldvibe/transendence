# AtlasMatch Dark Mode — Design System & Implementation Reference

This document consolidates the **AtlasMatch Dark Mode** design tokens, CSS custom properties for Angular, and the dark-mode authentication screens.

---

## 1. CSS Custom Properties (`:root.dark` / `[data-theme="dark"]`)

Drop these variables into your Angular global stylesheet (`styles.scss`) to match the dark-mode screens and Component Kit:

```css
:root.dark,
[data-theme="dark"] {
  /* Brand Accents */
  --am-brand-green: #1ec21e;
  --am-brand-red: #ff3030;

  /* Primary Interactive */
  --am-primary: #4be340;
  --am-on-primary: #003a01;
  --am-primary-container: #1ec21e;
  --am-on-primary-container: #004802;

  /* Stadium Surfaces */
  --am-background: #0d150b;
  --am-surface: #0d150b;
  --am-surface-container-lowest: #081007;
  --am-surface-container-low: #161e13;
  --am-surface-container: #1a2217;
  --am-surface-container-high: #242c21;
  --am-surface-container-highest: #2e372b;

  /* Text & Borders */
  --am-on-surface: #f2f6ee;
  --am-on-surface-variant: #bccbb3;
  --am-outline: #86957f;
  --am-outline-variant: #2e372b;

  /* Semantic Error */
  --am-error: #ffb4ab;
  --am-on-error: #690005;
  --am-error-container: #93000a;
  --am-on-error-container: #ffdad6;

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

## 2. Dark-Mode Authentication Screens

| Screen | Viewport | Route | Notes |
| :--- | :--- | :--- | :--- |
| **Login — Desktop (Dark)** | `1280×1024` | `/login` | Split-screen dark turf form + illuminated stadium panel |
| **Register — Desktop (Dark)** | `1280×1024` | `/register` | Exact fields (`email`, `displayName`, `password`, `terms`) + Google |
| **Login — Mobile (Dark)** | `390×884` | `/login` | Single-column layout, compact stadium header, 48px touch targets |
| **Register — Mobile (Dark)** | `390×884` | `/register` | Single-column layout with legal links (`/legal/terms`, `/legal/privacy`) |

---

## 3. Component Kit (Dark Mode)

The dedicated dark-mode Component Kit is stored alongside the dark-mode design system:
- **Buttons:** Primary (`#4BE340` / `#003A01`), loading spinner (zero layout shift), disabled, Google OAuth secondary, and icon-only visibility toggle.
- **Inputs:** Labeled email, text, focused ring (`#4BE340`), password with toggle, and accessible error state (`#FFB4AB`).
- **Checkbox:** Unchecked, checked, and error states for Terms & Privacy consent.
- **Alerts:** Form-level error banner (`#93000A` container / `#FFDAD6` text) with leading error icon.
- **Typography:** Playfair display/headlines paired with Alata body/labels.
