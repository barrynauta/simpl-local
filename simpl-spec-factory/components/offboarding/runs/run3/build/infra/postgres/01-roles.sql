-- Only creates the login roles. Grants are done by the backend's Flyway migration.
CREATE ROLE offboarding_app LOGIN PASSWORD 'offboarding_app-pw';
CREATE ROLE offboarding_retention LOGIN PASSWORD 'offboarding_retention-pw';
