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
