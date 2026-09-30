# CI — GitHub Actions build pipeline

This project runs a GitHub Actions pipeline (`.github/workflows/ci.yml`) on **every push**
and **every pull request**. It builds the backend and the frontend, runs the automated
tests, builds the Docker images, and boots + verifies the full stack with the project's
own Makefile verification. This page explains what CI is, how the pipeline works, and how
to run and verify the same steps locally.

---

## 1. What is CI?

**Continuous Integration (CI)** is the practice of automatically building (and testing)
the project every time someone pushes code, instead of only when a person remembers to
run the build on their own machine. If a change breaks the build, a test, the Docker
setup or the running application, CI flags it within minutes — before it can be merged or
break someone else's work. In short: **every push is proven to compile, pass its tests,
build its images, and produce a running, verified application.**

**Why GitHub Actions here?**

- Our code already lives on GitHub, and the repo rules require **green CI before a PR can
  merge** (`main` is protected — 1 approving review + green CI, see
  [`CONTRIBUTING.md`](../CONTRIBUTING.md)). GitHub Actions is GitHub's built-in CI: zero
  extra accounts, zero extra infrastructure.
- Workflows are just YAML files stored **in the repo** (`.github/workflows/`), so the
  pipeline is versioned, reviewed, and owned by the team like any other file — the
  backend lead (M1) owns it, per the team table in
  [`project.md` §12](project.md#12-team--ownership).
- GitHub's `ubuntu-latest` runners ship with Docker, Java, and Node preinstalled, so our
  Testcontainers-based backend tests, the Docker builds, and the Compose-based
  integration verification all run there with no extra setup.
- It is free for this usage (public repo / free tier minutes).

---

## 2. The pipeline

The workflow is a single job, `build`, on `ubuntu-latest`. Every stage must exit 0 for the
run to pass — there is no `|| true` and no `continue-on-error` anywhere: **a failed test,
Docker build or verification fails the CI run.**

```text
Build
  ↓
Tests
  ↓
Docker Build
  ↓
Integration Verification
  ↓
CI Success / Failure
```

### Trigger conditions

```yaml
on:
  push:
  pull_request:
```

Every `push` to any branch and every `pull_request` (opened, updated, or synchronized)
triggers the pipeline. There are no path or branch filters — anything that could be
merged gets built and verified.

### Step by step

| # | Stage | Steps | What happens |
|---|---|---|---|
| 1 | **Build** | Checkout → Set up Java 17 → Set up Node.js 22 → `npm ci` → `./mvnw -B verify` → `npm run build` | Compile and package the backend, produce the frontend production bundle (details below) |
| 2 | **Tests** | `npm test -- --watch=false --headless` | Frontend unit tests; the backend test suite already ran as part of `./mvnw verify` in stage 1 (details below) |
| 3 | **Docker Build** | `docker compose build` | Build the existing `backend/Dockerfile` and `frontend/Dockerfile` images via the project's own [`docker-compose.yml`](../docker-compose.yml) |
| 4 | **Integration Verification** | `make up && make verify` | Boot the full stack (PostgreSQL + API + Angular) and run the project's existing Makefile acceptance check |
| 5 | **Cleanup** | `docker compose down -v --remove-orphans --rmi local` (+ label-filtered force-remove + network prune) | Runs with `if: always()` — even after a failure — so the runner is never left with AtlasMatch containers, networks, volumes or images |

The job builds only images and runs verification — it never pushes images anywhere, and
it overrides three environment variables (`COMPOSE_PROJECT_NAME`, `POSTGRES_PORT`,
`API_PORT`, `WEB_PORT`) so the CI stack is isolated and can never collide with anything
else on the runner.

### Success / Failure

- **Success:** every step exits 0 → green ✓ run, and for PRs the check
  `Build, test, docker & integration verify` turns green, unblocking the merge.
- **Failure:** the first step that exits non-zero stops the job → red ✗. Later stages do
  not run (only the cleanup step still does, thanks to `if: always()`), and the run is
  marked failed. Backend tests, frontend tests, Docker builds and integration checks are
  all **hard gates** — none of them can be skipped or softened.

---

## 3. What each stage executes

### Backend build + tests

```bash
cd backend
./mvnw -B verify
```

The **Maven Wrapper** (`mvnw`, distribution 3.9.16 pinned in
`backend/.mvn/wrapper/maven-wrapper.properties`) — no Maven preinstall needed. `verify`
compiles the API, **runs the full backend test suite** (97 tests at the time of writing:
`@DataJpaTest` repository tests, `@WebMvcTest` controller tests, and a full-stack
`@SpringBootTest` journey test) and packages the Spring Boot jar.

The tests use **Testcontainers**: a real `postgres:17` container is started for the test
run (Docker is preinstalled on `ubuntu-latest` and locally wherever Docker Desktop/Engine
runs), so the suite exercises real SQL against a real database.

### Frontend checks

```bash
cd frontend
npm ci                                # exact install from package-lock.json (CI never runs npm install)
npm test -- --watch=false --headless  # ng test (vitest builder) in CI mode
npm run build                         # ng build → production bundle
```

- `npm test` runs the Angular unit tests through the `@angular/build:unit-test` builder
  (vitest + jsdom under the hood). The extra flags come from the builder's own schema:
  `--watch=false` makes it run once and exit (vitest would otherwise stay in watch mode
  and hang CI), `--headless` forces a CI-friendly run. At the time of writing: **2 tests
  in `src/app/app.spec.ts`, 2/2 passing**.
- `npm run build` runs `ng build` with the **production** configuration
  (`defaultConfiguration: production` in `frontend/angular.json`): AOT compile, bundle
  budgets (initial ≤ 1 MB error), output hashing → bundle in `dist/frontend`.
  Verified on 2026-09-30: initial total **213.69 kB**.

### Docker verification

```bash
docker compose build
```

Builds the two existing images **from the project's current configuration** — no Dockerfile
or Compose changes:

- `atlasmatch-api` ← `backend/Dockerfile` (multi-stage: Maven build with a BuildKit cache
  mount → `eclipse-temurin:17-jre` runtime)
- `atlasmatch-web` ← `frontend/Dockerfile` (node:22-bookworm-slim, `npm ci` at build time)

If either Dockerfile or the Compose file breaks, this stage fails CI. Images are never
pushed anywhere — they are only built to prove the Docker setup works.

### Integration verification

```bash
make up && make verify
```

The CI **reuses the project's existing Makefile verification** instead of duplicating the
logic in the workflow — the exact commands a developer runs locally:

1. `make up` boots the full stack from [`docker-compose.yml`](../docker-compose.yml):
   PostgreSQL (`db`) first, then the freshly built `api` and `web` images
   (`--build` keeps them in sync with the sources), and waits until `db` and `api` are
   **healthy** (compose healthchecks + the Makefile's `wait_healthy`).
2. `make verify` is the project's full acceptance check. It fails (non-zero exit) unless:
   - both containers are healthy,
   - **Flyway** shows every migration `success` (it hard-fails on any `success = false`
     row and on a missing `flyway_schema_history`),
   - all expected tables exist,
   - **seed data** counts are exact (cities 6, matches 12, hotels 30, restaurants 30,
     transport 18, places 24, roles 2),
   - the **backend** answers `http://localhost:$API_PORT/actuator/health` with `"UP"`,
   - the **frontend** answers on `http://localhost:$WEB_PORT/` with HTTP 200.

The workflow only overrides `COMPOSE_PROJECT_NAME` (`atlas-ci`) and the host ports
(`POSTGRES_PORT=55432`, `API_PORT=58080`, `WEB_PORT=54200`) so the verification stack is
fully isolated. The application code, database configuration, Dockerfiles and Compose
file are untouched.

### Docker cleanup

The last step runs with `if: always()`, so it executes even when a previous stage failed:

```yaml
- name: Cleanup Docker (stop stack, remove containers/networks/volumes/images)
  if: always()
  run: |
    docker compose down -v --remove-orphans --rmi local
    docker ps --filter "label=com.docker.compose.project=atlas-ci" --format '{{.Names}}' \
      | xargs -r docker rm -f
    docker network prune -f
```

It removes the stack's containers, network, database volume and locally built images —
nothing is left running on the runner after the job, regardless of the outcome.

---

## 4. How to test CI locally

Run the exact same commands the workflow runs. Prerequisites: Docker Desktop/Engine
running, Java 17, Node 22+ (`node -v`), GNU Make.

### Backend build + tests

```bash
cd backend
./mvnw -B verify        # Windows: mvnw.cmd -B verify
```

Expected: `[INFO] BUILD SUCCESS` with `Tests run: 97, Failures: 0, Errors: 0`
(verified on 2026-09-30, ~49 s).

### Frontend checks

```bash
cd frontend
npm ci                                # exact install from package-lock.json (what CI uses)
npm test -- --watch=false --headless  # 2/2 tests, exits when done
npm run build                         # production bundle → dist/frontend
```

> If `node_modules` is stale, `npm ci` fixes it: it deletes `node_modules` and reinstalls
> strictly from the lockfile. Never `npm install` into CI parity — CI never runs it.

### Docker build

```bash
docker compose build
```

Expected: `Image atlasmatch-api Built` and `Image atlasmatch-web Built`.

### Integration verification

```bash
make up        # boots PostgreSQL + api + web, waits for healthy
make verify    # migrations, tables, seed data, endpoints — exits non-zero on any failure
make down      # stop afterwards (keeps the DB volume; `make clean` also removes images)
```

Expected end of `make verify`:

```text
   ✔ backend  :8080 healthy — /actuator/health = UP
   ✔ frontend :4200 reachable (HTTP 200)

✔ Verification finished.
```

Both checks were re-verified on 2026-09-30. Note: `docker-compose.yml` pins the container
names (`atlas-db`, `backend`, `frontend`) and default ports (5432/8080/4200), so only one
stack can run at a time on a machine — stop any other AtlasMatch instance first. To run
an isolated copy the same way CI does, prefix with the workflow's overrides:

```bash
COMPOSE_PROJECT_NAME=atlas-ci POSTGRES_PORT=55432 API_PORT=58080 WEB_PORT=54200 make up
COMPOSE_PROJECT_NAME=atlas-ci POSTGRES_PORT=55432 API_PORT=58080 WEB_PORT=54200 make verify
COMPOSE_PROJECT_NAME=atlas-ci docker compose down -v --remove-orphans --rmi local
```

(The fixed `container_name`s still apply — a second copy needs its own machine or a
temporary name override, which is why CI runners are perfect for this.)

### Verify the workflow syntax/configuration

There is no workflow runner installed locally, so use these checks:

- **Editor / CLI lint:** open `.github/workflows/ci.yml` in an editor with YAML + Actions
  schema validation (VS Code does this via the built-in YAML extension). A malformed
  `on:`/`jobs:` tree shows up immediately.
- **Parse check** (valid YAML only, not Actions semantics):

  ```bash
  python3 -c "import yaml,sys; yaml.safe_load(open('.github/workflows/ci.yml')); print('YAML OK')"
  ```

- **GitHub-side validation:** GitHub validates the workflow when the commit is pushed. If
  the file is invalid, the run never starts and GitHub emails a
  *"Your workflow file was invalid"* notification — this catches Actions-specific errors
  (unknown action ref, bad step shape) that a YAML parser cannot.
- **Act (optional):** [`nektos/act`](https://github.com/nektos/act) runs the workflow in a
  local Docker container: `act push`. Results approximate but do not replace the real
  runner (different image, no automatic Docker socket on some setups).

---

## 5. How to test GitHub Actions

CI runs on GitHub's machines; the only way to exercise it for real is to push.

1. **Push a commit or open a pull request**

   ```bash
   git push origin <branch>        # e.g. git push -u origin ci/github-actions
   ```

   Every push triggers a run; opening/updating a PR triggers one too and shows it in the
   PR's **Checks** tab.

2. **Open the repository's Actions tab** — `https://github.com/<owner>/<repo>/actions`.
   The workflow appears in the left sidebar as **CI** (its `name:`).

3. **Open the CI workflow run** — the top entry, named after the commit message, with the
   branch and commit that triggered it.

4. **Inspect each step.** Expanding the job `Build, test, docker & integration verify`
   shows every step with its own ✓/✗:
   `Checkout` → `Set up Java 17` → `Set up Node.js 22` →
   `Install frontend dependencies` → `Build backend (compile, test, package)` →
   `Build frontend (production bundle)` → `Frontend unit tests` →
   `Build Docker images` → `Start stack and run integration verification (make verify)`
   → `Cleanup Docker`. A successful run is green on all of them; in the backend step's
   log you should see `BUILD SUCCESS` and `Tests run: 97, Failures: 0, Errors: 0`, in the
   frontend test step `Test Files  1 passed`, in the integration step
   `✔ Verification finished.`

5. **A failed command makes the workflow fail.** If any step exits non-zero — a failing
   test, a Docker build error, a `make verify` check — the run turns red ✗ and the PR
   check fails (merge is blocked). Steps after the failing one are skipped; only the
   cleanup step still runs. Nothing in the workflow hides failures: there is no `|| true`
   and no `continue-on-error`.

6. **Where to find the logs of the failed step.** Click the failed run → click the failed
   job → click the **red failed step** to expand its log. The log contains everything the
   command printed (Maven `[ERROR]` lines with file/line and the `<<< FAILURE!` test
   blocks, npm/Angular errors, Docker build output, or the `make verify` section with the
   ✖ message and the exact failing check). Scroll to the end first — the failing error is
   almost always in the last lines. Fix, `git push` again — a new run starts
   automatically; it turns green only when the whole pipeline passes.

---

## 6. Expected result

```text
Push / Pull Request
        ↓
GitHub Actions
        ↓
Backend build + tests ✓      (97 tests, Testcontainers Postgres)
Frontend checks ✓            (unit tests + production bundle)
Docker Build ✓               (api + web images)
Integration Verification ✓   (make up && make verify — migrations, seed, endpoints)
Cleanup ✓                    (always, even on failure)
        ↓
CI passed
```

Green CI on every PR is part of the team's
[Definition of Done](project.md#14-definition-of-done): *lint + build + tests green in
CI*.

---

## Maintenance notes

- **Bump Java** → edit `<java.version>` in `backend/pom.xml` **and** `java-version:` in
  `.github/workflows/ci.yml` (they must stay equal). The backend Dockerfile's base images
  pin Java 17 too.
- **Bump Node** → the workflow pins `22`; Angular's `engines` field in
  `frontend/package-lock.json` is the compatibility reference (so is the web Dockerfile).
- **Cache invalidation:** Maven cache re-keys automatically when `backend/pom.xml`
  changes; npm cache re-keys when `frontend/package-lock.json` changes.
- **Add a Makefile verification check** → it runs in CI automatically, no workflow change
  needed — that is the point of reusing `make verify`.
- **Integration port collisions** → the workflow isolates itself via
  `COMPOSE_PROJECT_NAME`/`*_PORT` env vars; adjust those in the workflow `env:` block if
  the defaults ever need to change.
- Questions about this workflow go to M1 (backend lead) — see
  [`team/01-backend-lead.md`](team/01-backend-lead.md).
