# Contributing

## Branches (GitHub Flow)

- `main` — stable, **protected**. All PRs target it directly; there is no `develop`.
- `feature/<area>-<topic>`, `fix/<topic>`, `chore/<topic>`, `docs/<topic>` — one branch per feature.
- Keep branches small and short-lived; rebase on `main` before opening the PR.

## Commits

Conventional Commits:

    feat(auth): add refresh token endpoint
    fix(catalog): correct distance filter rounding
    docs(api): document pagination shape

## Pull requests

- Target `main`, 1 approving review + green CI required.
- Small and focused — ideally one module or one page.
- API/filter/DTO changes are announced in the team channel **before** merging (frozen contract — see [docs/api-conventions.md](docs/api-conventions.md)).
- Every Flyway migration PR is co-reviewed by M1 (Flyway coordinator), whatever module it belongs to.

## Never commit

`.env`, secrets, `node_modules/`, `target/`, `dist/`, `.angular/`, IDE folders.
