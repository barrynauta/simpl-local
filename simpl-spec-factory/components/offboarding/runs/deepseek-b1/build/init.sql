-- Offboarding test stack store (E104, D123). Run once by the PostgreSQL administrator
-- (postgres) on first start. The schema itself is migrated by Liquibase as offboarding_owner.
--
-- These passwords are test-stack-only; the service image carries no password (MACH-07).

CREATE ROLE offboarding LOGIN PASSWORD 'offboarding-pw';
CREATE ROLE offboarding_owner LOGIN PASSWORD 'offboarding-owner-pw';
CREATE ROLE offboarding_retention LOGIN PASSWORD 'offboarding-retention-pw';

CREATE DATABASE offboarding OWNER offboarding_owner;

\connect offboarding

-- The application role connects and works in the public schema; table-level grants are
-- applied by Liquibase (attempt tables insert-only, the rest updatable).
GRANT CONNECT ON DATABASE offboarding TO offboarding, offboarding_retention;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
