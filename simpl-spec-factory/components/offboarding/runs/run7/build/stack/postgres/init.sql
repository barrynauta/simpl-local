-- Replayed by the postgres administrator at the first start and by the restore scenario (E122), from CREATE DATABASE on.
-- The roles exist already (00-roles.sh). Tables are created later by the service's Liquibase, as offboarding_owner.
CREATE DATABASE offboarding OWNER offboarding_owner;
GRANT CONNECT ON DATABASE offboarding TO offboarding, offboarding_retention;
\connect offboarding
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
