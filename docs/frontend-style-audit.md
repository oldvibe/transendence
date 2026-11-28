# Frontend styling audit

## Scope and approach

Static review of the frontend source under `frontend/src`, covering its 34 SCSS files, 33 HTML templates, and inline Angular template styles. The review focused on Tailwind utility classes, SCSS rules, repeated style patterns, theme tokens, and light/dark behavior. This is not a browser-based visual or computed-contrast audit.

The app has a global light/dark token setup in [`styles.scss`](../frontend/src/styles.scss#L150). Many component styles consume those shared variables, so they do not need separate `dark:` utilities or duplicate dark selectors. That said, the styling is not consistently theme-safe: several token definitions are malformed or missing, some components mix token families, and a few fixed colors bypass the theme.

## Findings

### 1. Card background token contains an unexpanded Sass variable

**Impact: Medium — the custom property does not resolve to a CSS color.**

[`styles.scss`](../frontend/src/styles.scss#L210) assigns a Sass variable directly inside a CSS custom property. Sass does not interpolate that value in this declaration, so the browser receives the literal `$stadium-night` token. This token is used by match cards, city cards, and session-check panels; there is no light-theme override for it.

```scss
/* styles.scss */
--atlas-card: $stadium-night;
```

```html
<!-- match-card.html -->
<a class="... bg-[var(--atlas-card)] ...">
```

**Recommendation:** assign a concrete color or interpolate the Sass variable (for example, `#{$stadium-night}`), and define an intentional light-theme card value if the card should differ by theme.

### 2. Dropdown shadow token is composed as if it were a single color

**Impact: Medium — the dropdown `box-shadow` declaration is invalid.**

[`styles.scss`](../frontend/src/styles.scss#L236) defines `--atlas-dropdown-shadow` as a complete comma-separated list of shadows, but [`dropdown.scss`](../frontend/src/app/shared/components/dropdown/dropdown.scss#L11) prepends another shadow-length sequence before substituting the token. The result is not a valid `box-shadow` value.

```scss
/* styles.scss */
--atlas-dropdown-shadow:
  0 2px 4px rgb(0 0 0 / 35%),
  0 8px 24px rgb(0 0 0 / 45%),
  0 0 0 1px rgb(255 255 255 / 8%);

/* dropdown.scss */
box-shadow: 0 0.75rem 2rem var(--atlas-dropdown-shadow);
```

**Recommendation:** use the shadow token directly (`box-shadow: var(--atlas-dropdown-shadow)`) or change the token to a color intended for the extra shadow layer.

### 3. Toast warning/info colors are not fully theme-aware; warning text token is undefined

**Impact: Medium — warning text styling falls back, and toast colors stay fixed across themes.**

The warning toast requests `--atlas-toast-warning-text`, which is not defined in the global theme tokens. Its color declaration therefore becomes invalid. Both warning and info backgrounds are set to literal yellow/blue values in the base and light-theme blocks, rather than adapting to the active palette.

```scss
/* styles.scss: base and light theme */
--atlas-toast-warning-bg: yellow;
--atlas-toast-info-bg: blue;

/* toast.scss */
.warning-toast {
  background-color: var(--atlas-toast-warning-bg);
  color: var(--atlas-toast-warning-text);
}
.info-toast {
  background-color: var(--atlas-toast-info-bg);
  color: var(--atlas-text);
}
```

**Recommendation:** define a foreground token for warning toasts and choose foreground/background pairs for warning and info in both themes.

### 4. Components mix two border token families with visibly different theme values

**Impact: Medium — surfaces that should share a border can look unrelated across themes.**

The theme palette provides `--border`, but `--atlas-border` is separately assigned: it follows the accent in the base theme and becomes translucent cyan in the light theme. Templates use both tokens for similar card and panel borders.

```scss
/* styles.scss */
--atlas-border: var(--atlas-accent);
/* light theme */
--atlas-border: #0ccfcf8e;
```

```html
<!-- match-card.html uses --atlas-border -->
class="... border border-[var(--atlas-border)] ..."

<!-- confirm-dialogue.html uses --border -->
class="... border border-[var(--border)] ..."
```

**Recommendation:** choose one canonical border token for standard surfaces, or explicitly document and consistently apply the distinct semantic roles (for example, neutral border versus accent border).

### 5. Duplicate utility stacks across shared message components and repeated panels

**Impact: Low — duplicated styling increases the chance that equivalent UI drifts over time.**

[`empty-message.html`](../frontend/src/app/shared/components/empty-message/empty-message.html#L1) and [`error-message.html`](../frontend/src/app/shared/components/error-message/error-message.html#L1) repeat the same outer wrapper and long responsive panel class lists. Their content differs, but most layout utilities are identical. In addition, the same session-check panel class list appears on all three state sections in [`session-check.html`](../frontend/src/app/features/auth/pages/session-check/session-check.html#L3).

```html
<!-- repeated in empty-message.html and error-message.html -->
<div class="flex w-full justify-center p-4 box-border">
  <div class="flex w-fit max-w-[calc(100%-2rem)] items-center gap-3.5 rounded-xl
    border ... bg-[var(--surface)] ... max-[30rem]:flex-wrap ...">
```

**Recommendation:** consider a shared utility class/component for the common message panel and a shared class for the repeated session-check section. Preserve the differences in icon, action, and state-specific text.

### 6. Global success snackbar declares two conflicting text colors

**Impact: Low — the theme-based text color is immediately overridden.**

In [`styles.scss`](../frontend/src/styles.scss#L344), `.success-snackbar` sets a theme token and then replaces it with literal green. The second declaration wins, so the declared theme text color has no effect; the literal green may also be difficult to read on the fixed red background.

```scss
.success-snackbar {
  background-color: red;
  color: var(--atlas-button-text);
  color: green;
}
```

**Recommendation:** remove the superseded declaration and choose a contrast-appropriate, theme-aware foreground/background pair.

## Light/dark coverage summary

- **Present:** global light and dark palette maps, explicit `[data-theme="light"]` / `[data-theme="dark"]` handling, and a `prefers-color-scheme: dark` fallback.
- **Mostly effective:** templates and component styles commonly use palette variables, which is an appropriate alternative to maintaining separate light/dark class lists.
- **Not complete:** card styling is affected by the malformed `--atlas-card`; dropdown shadows are invalid; toast warning/info styling has missing or fixed tokens; and border usage mixes distinct theme values. These findings mean the app should not be considered consistently styled in both themes until resolved.

Fixed white text in the auth-layout image overlay and fixed photo overlays on the home hero appear tied to imagery and were not flagged as theme defects based on static review alone.
