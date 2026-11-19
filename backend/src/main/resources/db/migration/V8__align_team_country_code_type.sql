-- V8: Hibernate maps Team.countryCode as VARCHAR(3), while V7 used CHAR(3).
-- Keep the existing team rows and constraints; only align the physical type so
-- schema validation succeeds on both upgraded and newly bootstrapped databases.
ALTER TABLE teams
    ALTER COLUMN country_code TYPE VARCHAR(3);
