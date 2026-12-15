# Continuous integration

The workflow is [`.github/workflows/ci.yml`](../.github/workflows/ci.yml). It runs on every
push and pull request, except when only Markdown files or `docs/` change.

## What it does

| # | Step | Command |
|---|---|---|
| 1 | Set up Java 17 and Node 22, install the frontend packages | `npm ci` |
| 2 | Compile, test and package the backend (Testcontainers PostgreSQL) | `./mvnw -B verify` |
| 3 | Build the frontend production bundle | `npm run build` |
| 4 | Run the frontend tests | `npm test -- --watch=false --headless` |
| 5 | Build the images and start the whole stack | `make up`, then `make ps` |
| 6 | Remove the stack, even after a failure | `make clean` |

The first failing step stops the job and turns the run red. Step 5 proves that the images
build and the containers start; it does not check that the pages answer.

The workflow sets `COMPOSE_PROJECT_NAME`, `POSTGRES_PORT`, `HTTP_PORT` and `HTTPS_PORT` so
its stack does not use the default names and ports.

## Run the same checks locally

You need Docker, Java 17, Node 22 and GNU Make.

```bash
cd backend && ./mvnw -B verify
cd ../frontend && npm ci && npm run build && npm test -- --watch=false --headless
cd .. && make up && make ps
curl -k https://localhost:4200/api/v1/cities   # the seeded host cities
```

Stop with `make down`. **`make clean` also deletes the database volume**, so do not use it
on a stack whose data you want to keep.

## Read a failed run

Open the repository's **Actions** tab, then the run, then the red step. The error is
usually in the last lines of its log.

## Maintenance

- **Java:** change `<java.version>` in `backend/pom.xml`, `java-version` in the workflow and
  the base images in `backend/Dockerfile` together.
- **Node:** change `node-version` in the workflow and the base image in
  `frontend/Dockerfile` together.
