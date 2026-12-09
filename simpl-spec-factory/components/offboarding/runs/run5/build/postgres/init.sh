#!/bin/sh
# Roles of E104, D123 and E122: schema owner (migrations, backup and restore), application role (insert-only on
# attempt entries), retention role (may only execute purge_attempts).
set -e
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<SQL
CREATE ROLE offboarding_owner LOGIN CREATEDB PASSWORD '${OFFBOARDING_OWNER_PASSWORD}';
CREATE ROLE offboarding LOGIN PASSWORD '${OFFBOARDING_APP_PASSWORD}' CONNECTION LIMIT 40;
CREATE ROLE offboarding_retention LOGIN PASSWORD '${OFFBOARDING_RETENTION_PASSWORD}';
ALTER DATABASE offboarding OWNER TO offboarding_owner;
SQL
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname offboarding <<SQL
ALTER SCHEMA public OWNER TO offboarding_owner;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
SQL
