#!/bin/sh
# Database roles (E122): the owner runs the migrations; the app role may only insert and read attempt entries;
# the retention role may only run purge_attempts. Passwords come from the environment only.
# Runs once on an empty data directory, before init.sql (which creates the database and its grants).
set -eu
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<SQL
CREATE ROLE offboarding_owner LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD '${OFFBOARDING_DB_OWNER_PASSWORD}';
CREATE ROLE offboarding LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD '${OFFBOARDING_DB_PASSWORD}';
CREATE ROLE offboarding_retention LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD '${OFFBOARDING_DB_RETENTION_PASSWORD}';
SQL
