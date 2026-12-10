# Server-Side Rendering (SSR) with Angular Universal

## Overview

Angular **Universal** (now branded as **Angular SSR**) is the official solution for rendering Angular applications on the server. It generates the initial HTML on the server and sends it to the client, where Angular hydrates the page making it interactive. This improves Time‑to‑First‑Content (TTFC), helps SEO, and enables better social‑share previews.

The current frontend is a **zoneless, signal‑based** Angular 21 application. It does not yet have SSR configured, but the required packages (`@angular/platform-server`, `@angular/ssr`) are available in the monorepo’s lockfile and can be added.

---

## 1. How Angular Implements SSR

| Piece | Purpose |
|------|----------|
| **`@angular/platform-server`** | Provides the `PlatformServerModule` that can render components on the server. |
| **`@angular/ssr`** | Exports the `provideServerRendering()` function and utilities for streaming, navigation, and hydration. |
| **`ng add @nguniversal/express-engine`** | Adds an Express server that bootstraps the Angular app, renders routes on request, and serves the resulting HTML. |
| **`angular.json`** | Gets new architect targets: `server`, `prerender`, and updated `build`/`serve` configs. |
| **`server.ts` (or `main.server.ts`)** | The entry point that creates the Express app, registers the Angular middleware, and listens on a port (usually 4000). |
| **Hydration** | On the client, Angular resumes the app by matching the server‑generated DOM and attaching event listeners. |

The typical flow:

1. Client request → Express receives it.
2. Express hands the request to Angular’s server renderer.
3. Angular renders the requested component (e.g., `AppComponent`) with the current state.
4. The full HTML string is sent as the response.
5. The browser receives HTML, paints it instantly, and then loads the JavaScript bundle.
6. Angular hydrates the page, making it interactive.

---

## 2. Advantages of SSR

| Benefit | Why it matters |
|---------|----------------|
| **Faster visible content** | Users see rendered HTML immediately, without waiting for the entire JavaScript bundle to download and bootstrap. |
| **SEO** | Search‑engine crawlers receive fully‑rendered HTML, so routes are indexable – critical for public‑facing content. |
| **Social sharing** | Platforms like LinkedIn, Twitter, and Discord pull metadata (title, description, image) from the rendered HTML, giving rich previews. |
| **Better performance on slow networks / devices** | The core payload is HTML only; the client‑side bundle still loads later for interactivity. |
| **Improved analytics** | Page views are recorded as soon as the HTML is sent, giving more accurate server‑side metrics. |

---

## 3. Getting Started with SSR in This Angular App

> **Note:** The following steps assume you are starting from the current codebase (Angular 21, zoneless, using Signals and Transloco). Some adjustments may be required if the app uses browser‑only APIs.

### 3.1. Install Required Packages

```bash
cd frontend
npm install @angular/platform-server @angular/ssr @nguniversal/express-engine
```

> The `package-lock.json` already contains these packages, so the install should be straightforward.

### 3.2. Add SSR Builder to `angular.json`

Angular CLI will add new architect targets. Roughly:

```json
{
  "projects": {
    "frontend": {
      "architect": {
        "build": { /* existing */ },
        "server": {
          "builder": "@nguniversal/express-engine/server",
          "options": {
            "browserTarget": "frontend:build",
            "serverTarget": "frontend:server"
          }
        },
        "server:production": {
          "builder": "@nguniversal/express-engine/server",
          "options": {
            "browserTarget": "frontend:build:production",
            "serverTarget": "frontend:server:production"
          }
        },
        "prerender": {
          "builder": "@nguniversal/exprender",
          "options": {
            "index": "frontend/dist/frontend/browser/index.html",
            "routes": ["*", "/about", "/catalog", "/matches"]
          }
        }
      }
    }
  }
}
```

The `ng add` command usually updates `angular.json` automatically.

### 3.3. Create the Server Entry Point

Add `src/main.server.ts`:

```ts
import { enableAppInitializer } from '@angular/platform-server';
import { provideServerRendering } from '@angular/ssr';
import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { appConfig } from './app/app.config';

export function serve() {
  const express = require('express');
  const app = express();

  // Server‑side rendering
  app.get('*.*', express.static('dist/frontend/browser', { maxAge: '1d' }));
  app.get('*', (req, res) => {
    res.sendFile('dist/frontend/browser/index.html'); // fallback
  });

  // Provide server rendering + app initializer
  enableAppInitializer();
  provideServerRendering();

  // Bootstrap the app on each request
  app.get('*', async (req, res) => {
    const { AppServerModule, ngUniversalModule } = await import('./app/app.server.module');
    const app = express();
    app.set('view engine', 'html');
    app.use(express.static('dist/frontend/browser', { maxAge: '1d' }));

    app.get('*', (req, res) => {
      res.render('index', { req, providers: [provideServerRendering()] });
    });

    // …listen etc.
  });

  const port = process.env.PORT || 4000;
  app.listen(port, () => console.log(`SSR server listening on ${port}`));
}
```

A more common pattern is to let `ng generate @nguniversal/express-engine` create the boilerplate.

### 3.4. Create a Server‑Side Module (`app.server.module.ts`)

```ts
import { NgModule } from '@angular/core';
import { ServerModule, transferState } from '@angular/platform-server';
import { BrowserModule } from '@angular/platform-browser';
import { RouterModule } from '@angular/router';

import { AppComponent } from './app.component';
import { AppRoutes } from './app.routes';

@NgModule({
  imports: [
    BrowserModule.withServerTransition({ appId: 'frontend' }),
    ServerModule,
    RouterModule.forRoot(AppRoutes.routes, { onSameUrlNavigation: 'reload' }),
  ],
  providers: [transferState],
  declarations: [AppComponent],
  bootstrap: [AppComponent],
})
export class AppServerModule {}
```

### 3.5. Update `app.config.ts` (or create an initializer) for SSR Compatibility

- Avoid importing things that only exist in the browser (`window`, `document`, localStorage) at the top level.
- Use the `isPlatformBrowser` guard:

```ts
import { isPlatformBrowser, isPlatformServer } from '@angular/common';
import { PLATFORM_ID } from '@angular/core';

export const appConfig: ApplicationConfig = {
  providers: [
    provideServerRendering(),
    {
      provide: APP_INITIALIZER,
      multi: true,
      deps: [],
      useFactory: () => {
        // Initialization that works both server and client
        return () => {};
      },
    },
  ],
};
```

- Where you need browser‑only logic, wrap it:

```ts
import { inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';

function someFn() {
  if (isPlatformBrowser(inject(PLATFORM_ID))) {
    // browser‑only code, e.g., window access
  }
}
```

### 3.6. Run the Server

After the above, you can build and start the Express server:

```bash
npm run build          # builds browser bundle
npm run start:ssr      # or: node dist/frontend/server/main.js
```

The server will listen on `http://localhost:4000` (or the port you configured). Requests like `http://localhost:4000/catalog` will return fully rendered HTML.

### 3.7. (Optional) Prerendering

If you want static HTML for a set of routes at build time, add a prerender configuration in `angular.json` and run:

```bash
npm run prerender
```

This generates static HTML under `dist/frontend/browser/` for the listed routes, which can be served from any static host.

---

## 4. Where SSR Is a Good Fit for This App

| Area | Reason |
|------|--------|
| **Home page (`/`)** | SEO‑critical landing page; metadata can be rendered server‑side for better discoverability. |
| **Catalog listing (`/catalog`)** | Products/lists that should appear in search results and shareable links. |
| **Match details (`/matches/:id`)** | Pages that may be linked from external sites or indexed by Google. |
| **Legal / privacy pages (`/legal`, `/terms`)** | Static content that rarely changes; prerendering works perfectly. |
| **Onboarding / auth flow entry points** | First‑time visitors need to see something quickly before they log in. |

### Scenarios where SSR adds clear value

- **Organic search traffic** – any page you want indexed.
- **Social link previews** – when users copy‑paste URLs into chat/apps.
- **Initial paint on slow connections** – users in regions with limited bandwidth see content sooner.
- **Progressive enhancement** – the app can be fully interactive after hydration, but the core content is already there.

---

## 5. Where SSR Should Not Be Used (or Be Cautious)

| Situation | Reason |
|-----------|--------|
| **Highly real‑time, user‑specific data** (e.g., live chat, dashboards that update per‑second) | SSR only gives the initial snapshot; subsequent updates must come from the client anyway, adding unnecessary server load. |
| **Pages behind strict auth that are never indexed** (e.g., `/account/*`, `/profile/* after login) | The SEO benefit is nil; the extra complexity of keeping server‑side state in sync is not justified. |
| **Complex UI widgets that rely on browser APIs** (e.g., canvas‑based drawing, WebGL, drag‑and‑drop with heavy DOM mutations) | Server rendering may be limited or require polyfills; the effort may outweigh the benefit. |
| **Frequently changing personalized content** (e.g., real‑time stock prices, per‑user notifications) | You would have to re‑render on every request, which can be costly; client‑side data fetching is more appropriate. |
| **Very small codebase with minimal SEO needs** | If the app is an internal tool or a private SPA, the marginal gain may not justify the added build and deployment steps. |

### In the context of this frontend

- **`/account/*`** currently has an unguarded `canActivate` (the guard evaluates to `[]`). This route should remain client‑side only until the guard logic is fixed.
- **Two‑factor settings** and **real‑time matching** are interactive, live‑updating features that are better served client‑side after hydration.
- **Google Identity service** imports a client ID from `environment.development`; if you enable SSR, ensure that code runs only in the browser (`isPlatformBrowser`) or it will crash on the server.

---

## 6. Checklist Before Enabling SSR

- [ ] Replace any top‑level `window`/`document` accesses with `isPlatformBrowser` guards.
- [ ] Ensure all services used server‑side are either **pure** or marked `providedIn: 'root'` with no browser‑only injections.
- [ ] Verify Transloco translations are available server‑side (they are, as they are just strings).
- [ ] Confirm the proxy config (`proxy.conf.json`) does not interfere with the SSR port; you may need to forward `/api` to the backend while letting the SSR server handle everything else.
- [ ] Run `npm run build && node dist/frontend/server/main.js` locally to ensure the server starts without errors.
- [ ] Add unit tests for any SSR‑related code (e.g., `isPlatformBrowser` usage) using the existing Vitest setup.

---

## 7. TL;DR – Minimal Steps to Get SSR Running

```bash
# 1. Install packages
npm i @angular/platform-server @angular/ssr @nguniversal/express-engine

# 2. Generate Express engine scaffolding
npx ng add @nguniversal/express-engine   # follow prompts (choose port 4000, etc.)

# 3. Verify angular.json now has `server` and `prerender` targets

# 4. Ensure no browser‑only code at module level; add isPlatformBrowser guards where needed

# 5. Build and start
npm run build
node dist/frontend/server/main.js   # visits http://localhost:4000

# 6. (Optional) Prerender critical routes
npm run prerender
```

After these steps, the app will serve fully‑rendered HTML for each request, giving you faster first paint and SEO benefits while keeping the existing client‑side interactivity intact.

---

## 8. Known Defects That May Need Attention Before SSR

| Defect | Impact | Fix suggestion |
|--------|--------|----------------|
| `canActivate: [authGuard].filter(a => !a)` in `/account/*` → empty guard array → **unguarded routes** | Security / routing issue; may cause server‑side rendering to expose unauthenticated pages. | Fix the guard logic or move `/account/*` to client‑only rendering. |
| `google-identity.service.ts` imports `environment.development.GOOGLE_CLIENT_ID` at top level | Will crash on server because `environment` may be undefined or the import expects a browser context. | Wrap the import/client‑initialization in `isPlatformBrowser` guard. |
| Dead files: `features/explore/**`, `trips.service.ts`, `auth-redirect.ts`, `session-banner.ts`, `dropdown-container.ts` | Unused code can bloat the bundle; may contain browser‑only references. | Remove or archive them. |
| `public/i18n/dar.json` unused; `ar.json` missing older subtrees | No direct SSR impact, but cleanup improves bundle size. | Delete or relocate as appropriate. |
| Duplicate `matchDetailPage` key in `fr.json` | May cause translation errors; not SSR‑specific but worth fixing. | Consolidate the key. |

Addressing these before going live with SSR will prevent runtime errors on the server and keep the bundle lean.

---

### References

- Angular Documentation – [Angular Universal (SSR)](https://angular.dev/ssr)
- `@nguniversal/express-engine` README – installation & configuration guide.
- `frontend/angular.json` – current build/serve configuration.
- `frontend/package.json` – dependency list (currently missing SSR packages).
- `frontend/src/app/app.config.ts` – current providers and initializer setup.
- `frontend/src/app/app.routes.ts` – route table (used for SSR route matching).

---

*This document is intended as a practical guide for adding Server‑Side Rendering to the existing Angular frontend. Adapt the steps to your deployment environment and iteratively enable routes as needed.*