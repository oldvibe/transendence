# AtlasMatch Typography — Latin & Arabic Reference

This document defines the chosen font families, type scale, RTL/Arabic rules, and CSS custom properties for **AtlasMatch** across English, French, and Arabic (`dir="rtl"`).

---

## 1. Chosen Font Families

| Script / Role | Font Family | Weights | Usage |
| :--- | :--- | :--- | :--- |
| **Latin Display & Wordmark** | **Playfair** (`serif`) | `600`, `700` | AtlasMatch wordmark (`dir="ltr"`), hero statements, and page headings |
| **Latin UI & Body** | **Alata** (`sans-serif`) | `400` | Form labels, inputs, buttons, helper text, and body copy (EN / FR) |
| **Arabic Display & UI** | **Cairo** (`sans-serif`) | `400`, `600`, `700` | All Arabic headings, form labels, inputs, buttons, and RTL body copy |
| **Monospace / Technical** | **Spline Sans Mono** (`monospace`) | `400`, `500` | Route identifiers, token references, and technical documentation |

---

## 2. Google Fonts Import

Load all four families together in Angular's `index.html` so switching between `EN`, `FR`, and `AR` incurs no font flash:

```html
<link
  href="https://fonts.googleapis.com/css2?family=Alata&family=Cairo:wght@400;600;700&family=Playfair:ital,opsz,wght@0,5..1200,600..700;1,5..1200,600..700&family=Spline+Sans+Mono:wght@400;500&display=swap"
  rel="stylesheet"
/>
```

---

## 3. CSS Custom Properties (`--am-font-*`)

Compatible with both `LIGHT_MODE_SYSTEM.md` and `DARK_MODE_SYSTEM.md`:

```css
:root {
  --am-font-display: "Playfair", serif;
  --am-font-body: "Alata", sans-serif;
  --am-font-arabic: "Cairo", "Alata", sans-serif;
  --am-font-mono: "Spline Sans Mono", monospace;
}

:root[lang="ar"],
[dir="rtl"] {
  --am-font-display: "Cairo", "Playfair", sans-serif;
  --am-font-body: "Cairo", "Alata", sans-serif;
}
```

> **Brand Wordmark Rule:** Even in `dir="rtl"` Arabic layouts, the `AtlasMatch` wordmark remains `"Playfair"` with `dir="ltr"` so the brand mark stays visually consistent across all locales.

---

## 4. Type Scale (Desktop & Mobile)

| Token | Font Family (Latin / Arabic) | Size | Weight | Line Height | Letter Spacing |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `display-lg` | Playfair / Cairo | `48px` | `700` | `54px` | `-0.5px` |
| `display-lg-mobile` | Playfair / Cairo | `32px` | `700` | `38px` | `-0.25px` |
| `headline-lg` | Playfair / Cairo | `36px` | `700` | `42px` | `-0.25px` |
| `headline-lg-mobile` | Playfair / Cairo | `28px` | `700` | `34px` | `-0.25px` |
| `headline-md` | Playfair / Cairo | `24px` | `600` | `30px` | `0px` |
| `title-lg` | Alata / Cairo | `18px` | `400` (`600` AR) | `26px` | `0px` |
| `body-lg` | Alata / Cairo | `16px` | `400` | `24px` | `0px` |
| `body-md` | Alata / Cairo | `14px` | `400` | `21px` | `0px` |
| `label-lg` | Alata / Cairo | `14px` | `400` (`600` AR) | `20px` | `0.1px` |
| `label-md` | Alata / Cairo | `12px` | `400` | `16px` | `0.4px` (`0px` AR) |
| `label-sm` | Alata / Cairo | `12px` | `400` | `16px` | `0.5px` (`0px` AR) |
| `mono-sm` | Spline Sans Mono | `12px` | `400` | `16px` | `0px` |

---

## 5. Arabic RTL Implementation Notes

- **Zero letter-spacing in Arabic:** Arabic script is cursive and connected; never apply positive `letter-spacing` (`tracking-wider`, `0.4px`, etc.) or `uppercase` to Arabic text.
- **Numeric & email inputs:** Keep `inputmode="email"` fields and passwords readable, and use `dir="ltr"` on placeholder/email strings when needed while keeping labels aligned to the RTL start edge.
- **Line-height breathing room:** Cairo's `21px`–`24px` line heights prevent ascender/diacritic clipping on form labels, validation errors, and legal links.
