# CI — GitHub Actions build pipeline

This project runs a GitHub Actions pipeline (`.github/workflows/ci.yml`) that builds the
backend and the frontend on **every push** and **every pull request**. This page explains
what CI is, how the pipeline works, and how to run and verify the same steps locally.

---

## 1. What is CI?

**Continuous Integration (CI)** is the practice of automatically building (and testing)
the project every time someone pushes code, instead of only when a person remembers to
run the build on their own machine. If a change breaks the build or a test, CI flags it
within minutes — before it can be merged or break someone else's work. In short:
**every push is proven to compile, pass its tests, and produce a working bundle.**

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
  Testcontainers-based backend tests run there with no extra setup.
- It is free for this usage (public repo / free tier minutes).

---

## 2. How the CI pipeline works

The workflow is a single job, `build`, on `ubuntu-latest`:

```text
Checkout
   ↓
Setup Java + Node
   ↓
Install dependencies
   ↓
Build backend
   ↓
Build frontend
   ↓
Success / Failure
```

### Trigger conditions

```yaml
on:
  push:
  pull_request:
```

Every `push` to any branch and every `pull_request` (opened, updated, or synchronized)
triggers the pipeline. There are no path or branch filters — anything that could be
merged gets built.

### Step by step

| # | Step | What it does | Why this configuration |
|---|---|---|---|
| 1 | **Checkout** | `actions/checkout@v4` fetches the pushed commit | The code under test |
| 2 | **Set up Java 17** | `actions/setup-java@v4`, Temurin, **Java 17** | Matches `<java.version>17</java.version>` in [`backend/pom.xml`](../backend/pom.xml); `cache: maven` caches the local Maven repo keyed on `backend/pom.xml` |
| 3 | **Set up Node.js 22** | `actions/setup-node@v4`, **Node 22** | Project prerequisite is "Node 22+" ([`project.md` §7](project.md#7-getting-started)); Angular 21 engines require `^20.19.0 \|\| ^22.12.0 \|\| >=24.0.0`. `cache: npm` caches `~/.npm` keyed on `frontend/package-lock.json` |
| 4 | **Install frontend dependencies** | `npm ci` in `frontend/` | Clean install **from the lockfile** (`package-lock.json`, lockfile v3) — exact, reproducible versions, faster and stricter than `npm install` |
| 5 | **Build backend** | `./mvnw -B verify` in `backend/` | The **Maven Wrapper** (`mvnw`, distribution 3.9.16 pinned in `backend/.mvn/wrapper/maven-wrapper.properties`) — no Maven preinstall needed. `verify` compiles, runs the tests (97 at the time of writing), and packages the Spring Boot jar. Tests use Testcontainers with real Postgres 17; Docker is preinstalled on `ubuntu-latest` |
| 6 | **Build frontend** | `npm run build` in `frontend/` | Runs `ng build`, which uses the **production** configuration (`defaultConfiguration: production` in [`frontend/angular.json`](../frontend/angular.json)): AOT compile, budgets (initial ≤ 1 MB error), output hashing → bundle in `dist/frontend` |

### Success / Failure

- **Success:** every step exits 0 → the run gets a green ✓ and, for PRs, the check
  `Build backend & frontend` turns green, unblocking the merge.
- **Failure:** the first step that exits non-zero stops the job → red ✗. Later steps do
  not run. Because steps are ordered backend → frontend, a backend failure means the
  frontend step never starts.
- Backend builds and frontend builds run **sequentially in one job** (not parallel
  matrices) to keep this pipeline simple; both are fast enough (roughly a minute each,
  plus dependency download on the first run — later runs reuse the Maven and npm caches).

---

## 3. How to test CI locally

Run the exact same commands the workflow runs. Nothing here needs Docker Compose or a
running database — Testcontainers starts its own Postgres container for the tests.

Prerequisites: Docker Desktop/Engine running, Java 17, Node 22+ (`node -v`).

### Backend build

```bash
cd backend
./mvnw -B verify        # Windows: mvnw.cmd -B verify
```

Expected last lines:

```text
[INFO] BUILD SUCCESS
```

On 2026-09-30 this compiled the API, ran **97 tests (0 failures, 0 errors)** and produced
`backend/target/atlas-api-0.0.1-SNAPSHOT.jar`.

### Frontend build

```bash
cd frontend
npm ci                  # exact install from package-lock.json (what CI uses)
npm run build           # ng build → production bundle
```

Expected output ends with:

```text
Application bundle generation complete.
Output location: …/frontend/dist/frontend
```

Verified on 2026-09-30: initial total **213.69 kB**, emitted to `dist/frontend`.

> If `node_modules` is stale, `npm ci` fixes it: it deletes `node_modules` and reinstalls
> strictly from the lockfile. Never `npm install` into CI parity — CI never runs it.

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

## 4. How to test GitHub Actions

CI runs on GitHub's machines; the only way to exercise it for real is to push.

1. **Push the commit to GitHub**

   ```bash
   git push origin <branch>        # e.g. git push -u origin ci/github-actions
   ```

2. **Open the repository's Actions tab** — `https://github.com/<owner>/<repo>/actions`.
   The workflow appears in the left sidebar as **CI** (its `name:`).

3. **Find the CI workflow run** — the top entry, named after the commit message
   (`ci: add github actions build pipeline`), with the branch and the commit that
   triggered it. `push` and `pull_request` runs are separate entries; PR runs also appear
   in the PR's **Checks** tab.

4. **What a successful run looks like**

   - Green ✓ on the run and on the single job **Build backend & frontend**.
   - Expanding the job shows all six steps with green ✓:
     `Checkout` → `Set up Java 17` → `Set up Node.js 22` →
     `Install frontend dependencies` → `Build backend (compile, test, package)` →
     `Build frontend (production bundle)`.
   - In the backend step's log you should see `BUILD SUCCESS` and the test summary
     (`Tests run: 97, Failures: 0, Errors: 0`); in the frontend step,
     `Application bundle generation complete`.
   - On the PR: the **CI / Build backend & frontend** check is green and merge is allowed.

5. **Identifying a failed step and reading its logs**

   - A failed run shows a red ✗ on the run and on the exact step that failed; steps after
     it are grey (skipped).
   - Click the failed job, then click the **failed step** to expand its log — the log
     contains everything the command printed (Maven `[ERROR]` lines with file/line, test
     failure reports, or npm/Angular errors). Scroll to the end first: the failing error
     is almost always in the last lines.
   - The Maven log lists every failing test class under `<<< FAILURE!` above the final
     `Tests run: …, Failures: …` summary — the workflow does not upload reports as
     artifacts, so the log is the source of truth.
   - Fix, `git push` again — a new run starts automatically on the same PR/branch. The
     red ✗ becomes green ✓ only when the whole pipeline passes.

---

## 5. Expected result

```text
Push / Pull Request
        ↓
GitHub Actions
        ↓
Backend build ✓
Frontend build ✓
        ↓
CI passed
```

Green CI on every PR is part of the team's
[Definition of Done](project.md#14-definition-of-done): *lint + build + tests green in
CI*.

---

## Maintenance notes

- **Bump Java** → edit `<java.version>` in `backend/pom.xml` **and** `java-version:` in
  `.github/workflows/ci.yml` (they must stay equal).
- **Bump Node** → the workflow pins `22`; Angular's `engines` field in
  `frontend/package-lock.json` is the compatibility reference.
- **Cache invalidation:** Maven cache re-keys automatically when `backend/pom.xml`
  changes; npm cache re-keys when `frontend/package-lock.json` changes.
- Questions about this workflow go to M1 (backend lead) — see
  [`team/01-backend-lead.md`](team/01-backend-lead.md).
