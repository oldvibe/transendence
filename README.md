# AtlasMatch — World Cup 2030 Travel & Community Platform

Choose a match or city -> discover the city -> plan your trip -> connect with other fans.

## Stack

| Layer    | Tech                                                         |
|----------|--------------------------------------------------------------|
| Backend  | Java 21, Spring Boot, Spring Security (JWT), JPA, WebSocket   |
| Frontend | Angular (standalone), TypeScript, SCSS, Angular Material      |
| Database | PostgreSQL 17 with Flyway migrations                          |

## Quick start

    docker compose up -d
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
