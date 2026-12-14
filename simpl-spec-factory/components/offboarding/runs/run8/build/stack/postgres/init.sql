-- Run by the postgres entrypoint after 10-roles.sh, and replayed by the restore scenario (E122), from the first database statement on.
-- Tables are created later by the service's Liquibase, as offboarding_owner.
CREATE DATABASE offboarding OWNER offboarding_owner;
GRANT CONNECT ON DATABASE offboarding TO offboarding, offboarding_retention;
\connect offboarding
GRANT ALL ON SCHEMA public TO offboarding_owner;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
