-- Runs once on an empty data directory, as the postgres superuser.
CREATE ROLE offboarding_owner LOGIN PASSWORD 'offboarding_owner-pw';
CREATE ROLE offboarding LOGIN PASSWORD 'offboarding-pw';
CREATE ROLE offboarding_retention LOGIN PASSWORD 'offboarding_retention-pw';
CREATE DATABASE offboarding OWNER offboarding_owner;
REVOKE ALL ON DATABASE offboarding FROM PUBLIC;
GRANT CONNECT ON DATABASE offboarding TO offboarding, offboarding_retention;
\connect offboarding
ALTER SCHEMA public OWNER TO offboarding_owner;
REVOKE ALL ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
-- Table grants are done by the backend's Liquibase migration (running as offboarding_owner).
