# Dependency security

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

`npm audit --omit=dev` reported 1 high package (`@angular/router@21.2.23`) with SSR advisories [GHSA-ff3f-86qr-9cv3](https://github.com/advisories/GHSA-ff3f-86qr-9cv3), [GHSA-62vg-58rm-qff7](https://github.com/advisories/GHSA-62vg-58rm-qff7), [GHSA-57xq-rjx2-v5xh](https://github.com/advisories/GHSA-57xq-rjx2-v5xh). SSR deployment applicability remains unverified. Attempted Angular 21 patch update did not resolve peer dependencies; npm update left packages and lockfile unchanged. No `--force` or `--legacy-peer-deps` used. Maven and container dependency vulnerability scans not performed.

## Second pass, 2026-12-15

The statement that the update did not resolve was true for the attempt it describes. npm updated the Angular packages one at a time, and each one requires the exact version of the others. Removing only the seven framework entries from the lockfile let npm resolve them together.

| | Before | After |
|---|---|---|
| Angular framework packages | 21.2.23 | 21.2.27 |
| Angular CLI / build | 21.2.26 / 21.2.24 | 21.2.33 |
| Vite / Vitest | 7.3.6 / 4.1.11 | 7.3.8 / 4.1.12 |
| `npm audit --omit=dev` | 1 high | 0 |
| `npm audit` | 30 (3 critical, 8 high) | 15 (1 high) |

`package.json` is unchanged; only `package-lock.json` differs. Verified with `npm ci`, `npm ls`, all tests, the production build and the browser checks. Clearing the last 15 needs `npm audit fix --force`, which was not used.

## Third pass, 2026-12-16

`npm audit --omit=dev`: 0. `npm audit`: 16 in development tools (15 moderate, 1 high: `tar`); clearing them needs `--force`, not used. No dependency changed. Maven and container image scans were not done.
