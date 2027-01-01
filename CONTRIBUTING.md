# Contributing

## Branches

- `main` — stable version. It only receives `dev`, once `dev` is tested.
- `dev` — integration branch. All feature PRs target it.
- `feature/<area>-<topic>`, `fix/<topic>`, `chore/<topic>`, `docs/<topic>` — one branch per feature.
- Keep branches small and short-lived; update them from `dev` before opening the PR.

## Commits

Conventional Commits:

    feat(auth): add two-factor sign-in
    fix(catalog): correct distance filter rounding
    docs(api): document pagination shape

## Pull requests

- Target `dev`, 1 approving review + green CI required.
- Small and focused — ideally one module or one page.
- API/filter/DTO changes are announced in the team channel **before** merging (frozen contract — see [the API boundary in the README](README.md#architecture-at-a-glance)).
- Every Flyway migration PR is co-reviewed by M1 (Flyway coordinator), whatever module it belongs to.

## Never commit

`.env`, secrets, `node_modules/`, `target/`, `dist/`, `.angular/`, IDE folders.
