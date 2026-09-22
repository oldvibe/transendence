#!/usr/bin/env bash
# ============================================================
#  AtlasMatch — part 2: config, docs and root files
#  Run from the REPO ROOT (must contain atlas-api/ and atlas-web/)
#  Save with LF line endings (VS Code: "End of Line Sequence" -> LF)
# ============================================================
set -e

API="atlas-api"
WEB="atlas-web"
RES="$API/src/main/resources"

[ -d "$API" ] && [ -d "$WEB" ] || { echo "✖ Run me from the repo root"; exit 1; }

if grep -q $'\r' "$0" 2>/dev/null; then
  echo "⚠ CRLF line endings detected in this script."
  echo "  Fix with:  sed -i 's/\r\$//' setup-structure.sh   then re-run."
  exit 1
fi

# ---------------------------------------------------------------- safety -----
# This is a ONE-SHOT scaffold script written for the empty project skeleton.
# It truncates the Flyway migrations and overwrites README.md / docs/*.md with
# its embedded versions, so running it on a populated repository destroys real
# work. Refuse unless the repo still looks uninitialised — or force explicitly.
if [ "$1" != "--force" ]; then
  for f in "$RES"/db/migration/V*.sql; do
    [ -f "$f" ] || continue
    if grep -q "CREATE TABLE" "$f"; then
      echo "✖ Refusing to run: $f already contains real migrations."
      echo "  This script would truncate it. Re-run with --force only if you really want that."
      echo "  For the normal workflow (start the stack, run migrations) use:  make"
      exit 1
    fi
  done
fi

echo "⚠ WARNING: this scaffold OVERWRITES README.md and docs/*.md with its embedded versions."
echo "  The embedded docs may lag behind the maintained ones (team/00-05, docs/README.md, project.md)."
echo "  Docs in docs/team/ are never touched, but review any diff to root README.md and docs/ after running."

echo "▶ 1/6  Ensuring directory structure exists..."
PKG="$API/src/main/java/ma/wcupatlas"
mkdir -p "$PKG/config" "$PKG/shared" "$PKG/architecture"
for d in entity dto exception security mapper validation; do
  mkdir -p "$PKG/shared/$d"; touch "$PKG/shared/$d/.gitkeep"
done
touch "$PKG/architecture/.gitkeep"

MODULES="auth user cities matches hotels restaurants transport places trips bookings favorites reviews community chat admin"
for m in $MODULES; do
  for d in controller service repository entity dto mapper; do
    mkdir -p "$PKG/modules/$m/$d"; touch "$PKG/modules/$m/$d/.gitkeep"
  done
done

mkdir -p "$RES/db/migration" "$API/src/test/java/ma/wcupatlas/support" "$API/src/test/java/ma/wcupatlas/architecture"
touch "$API/src/test/java/ma/wcupatlas/support/.gitkeep" "$API/src/test/java/ma/wcupatlas/architecture/.gitkeep"
printf -- '-- V1: users, roles, cities, matches\n'          > "$RES/db/migration/V1__create_core_schema.sql"
printf -- '-- V2: hotels, restaurants, transport, places\n' > "$RES/db/migration/V2__create_catalog_schema.sql"
printf -- '-- V3: demo/reference seed data\n'               > "$RES/db/migration/V3__seed_demo_data.sql"

mkdir -p "$WEB/src/environments" \
         "$WEB/src/app/core/auth" "$WEB/src/app/core/interceptors" "$WEB/src/app/core/services" \
         "$WEB/src/app/core/layout/navbar" "$WEB/src/app/core/layout/footer" \
         "$WEB/src/app/shared/components/place-card" "$WEB/src/app/shared/components/loading-spinner" \
         "$WEB/src/app/shared/components/empty-state" "$WEB/src/app/shared/components/error-message" \
         "$WEB/src/app/shared/pipes" "$WEB/src/app/shared/validators" \
         "$WEB/src/app/features/auth/pages/login" "$WEB/src/app/features/auth/pages/register" \
         "$WEB/src/app/features/home" "$WEB/src/app/features/cities" "$WEB/src/app/features/matches" \
         "$WEB/src/app/features/discover/hotels" "$WEB/src/app/features/discover/restaurants" \
         "$WEB/src/app/features/discover/transport" "$WEB/src/app/features/discover/places" \
         "$WEB/src/app/features/trips" "$WEB/src/app/features/community" "$WEB/src/app/features/admin"
find "$WEB/src/app" -type d -empty -exec touch {}/.gitkeep \;
mkdir -p docs/uml .github/workflows
touch docs/uml/.gitkeep

echo "▶ 2/6  README.md ..."
cat > README.md <<'EOF'
# AtlasMatch — World Cup 2030 Travel & Community Platform

Choose a match or city -> discover the city -> plan your trip -> connect with other fans.

## Stack

| Layer    | Tech                                                         |
|----------|--------------------------------------------------------------|
| Backend  | Java 21, Spring Boot, Spring Security (JWT), JPA, WebSocket   |
| Frontend | Angular (standalone), TypeScript, SCSS, @stomp/stompjs                        |
| Database | PostgreSQL 17 with Flyway migrations                          |

## Quick start

    docker compose up -d db
    cd atlas-api && ./mvnw spring-boot:run
    cd atlas-web && npm install && npm start

- API:     http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- Web:     http://localhost:4200

## Structure

- atlas-api/  modular monolith: modules/<feature>/{controller,service,repository,entity,dto,mapper}
- atlas-web/  core/ (auth, interceptors, services, layout), shared/ (dumb components), features/ (lazy pages)

## Team

| # | Owner                | Scope                                                        |
|---|----------------------|--------------------------------------------------------------|
| 1 | Backend lead         | root/config, security, CI, Docker, database                  |
| 2 | Backend auth         | auth, user, JWT, roles                                       |
| 3 | Backend catalog      | cities, matches, hotels, restaurants, transport, places      |
| 4 | Frontend foundation  | core/, routing, interceptors, guards, layout                 |
| 5 | Frontend features    | shared/ components, cities and matches pages                 |

## Rules

- Flyway owns the schema (ddl-auto: validate). Never edit the DB by hand.
- The user module owns User and Role. The auth module owns only login, JWT and RefreshToken.
- Business entities live in community. The chat module is only a WebSocket adapter.
EOF

echo "▶ 3/6  docs/ ..."
cat > docs/architecture.md <<'EOF'
# Architecture — AtlasMatch

Angular SPA (standalone components)
      |  REST/JSON  +  /ws (STOMP)
Spring Boot modular monolith
      |  JPA / Flyway
PostgreSQL 17

## Modules

auth, user, cities, matches, hotels, restaurants, transport, places,
trips, bookings, favorites, reviews, community, chat, admin

## Deferred

ai, payments (adapter later), notifications, maps integration
EOF

cat > docs/api-conventions.md <<'EOF'
# API Conventions

- Base path: /api
- Resources: plural nouns — /api/hotels, /api/cities/{id}
- Auth header: Authorization: Bearer <jwt>
- Pagination: ?page=0&size=20&sort=name,asc
  Response: { content, page, size, totalElements, totalPages }
- Error shape: { timestamp, status, error, message, path, fieldErrors[] }
- Codes: 200 / 201 / 204, 400 validation, 401 unauthenticated,
  403 forbidden, 404 not found, 409 conflict
EOF

cat > docs/database.md <<'EOF'
# Database

PostgreSQL 17. Flyway migrations live in atlas-api/src/main/resources/db/migration

- UUID primary keys plus created_at / updated_at (AuditableEntity)
- @Version optimistic locking on availability and booking rows
- Listing inheritance: @Inheritance(strategy = JOINED), or single table plus a type enum
- No hand edits. Every change is a new migration file.
EOF

echo "▶ 4/6  CI workflow ..."
cat > .github/workflows/ci.yml <<'EOF'
name: CI

on:
  push:
    branches: [ main ]
  pull_request:

jobs:
  backend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: atlas-api
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - run: chmod +x mvnw
      - run: ./mvnw -B verify -DskipTests

  frontend:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: atlas-web
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-node@v4
        with:
          node-version: '22'
          cache: npm
          cache-dependency-path: atlas-web/package-lock.json
      - run: npm ci
      - run: npm run build
EOF

echo "▶ 5/6  Angular environments, proxy and Spring profile ..."
cat > "$WEB/proxy.conf.json" <<'EOF'
{
  "/api": { "target": "http://localhost:8080", "secure": false, "changeOrigin": true },
  "/ws":  { "target": "ws://localhost:8080",  "secure": false, "ws": true }
}
EOF

cat > "$WEB/src/environments/environment.ts" <<'EOF'
export const environment = {
  production: true,
  apiUrl: '/api',
  wsUrl: '/ws',
};
EOF

cat > "$WEB/src/environments/environment.development.ts" <<'EOF'
export const environment = {
  production: false,
  apiUrl: '/api',
  wsUrl: '/ws',
};
EOF

cat > "$RES/application-dev.yml" <<'EOF'
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/atlas}
    username: ${SPRING_DATASOURCE_USERNAME:atlas}
    password: ${SPRING_DATASOURCE_PASSWORD:atlas}
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: true
  flyway:
    enabled: true
    locations: classpath:db/migration
logging:
  level:
    ma.wcupatlas: DEBUG
EOF

echo "▶ 6/6  Wiring the Angular dev proxy into package.json ..."
if command -v node >/dev/null 2>&1; then
  node -e "
    const fs=require('fs'),p='$WEB/package.json';
    const j=JSON.parse(fs.readFileSync(p,'utf8'));
    j.scripts=j.scripts||{};
    j.scripts.start='ng serve --proxy-config proxy.conf.json';
    fs.writeFileSync(p,JSON.stringify(j,null,2)+'\n');
    console.log('   ok: npm start now uses the API proxy');
  "
else
  echo "   ! node not found — add \"start\": \"ng serve --proxy-config proxy.conf.json\" to atlas-web/package.json"
fi

echo
echo "Done. Verifying:"
for f in README.md .gitignore .env.example docker-compose.yml .editorconfig CONTRIBUTING.md \
         docs/architecture.md docs/api-conventions.md docs/database.md \
         .github/workflows/ci.yml atlas-web/proxy.conf.json \
         atlas-api/src/main/resources/application-dev.yml; do
  [ -f "$f" ] && echo "  ok  $f" || echo "  MISSING  $f"
done
