# Database

PostgreSQL 17. Flyway migrations live in atlas-api/src/main/resources/db/migration

- UUID primary keys plus created_at / updated_at (AuditableEntity)
- @Version optimistic locking on availability and booking rows
- Listing inheritance: @Inheritance(strategy = JOINED), or single table plus a type enum
- No hand edits. Every change is a new migration file.
