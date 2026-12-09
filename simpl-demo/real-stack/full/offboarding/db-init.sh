#!/bin/sh
# Phase 5: the three database roles of the Off-boarding service (run 5: spec-factory-runs/simpl-open-offboarding-run5/build/work/postgres/init.sh, decisions E104, D123, E122):
# schema owner (migrations), application role (insert-only on attempt entries, enforced by the migration grants), retention role (may only execute purge_attempts).
# The shared postgres already has the database `offboarding` with an owner role `offboarding` (init/01-databases.sh), so this script is idempotent and works on a running postgres:
# it creates the owner and retention roles, gives the existing role `offboarding` the application password and makes the owner the owner of the database and the schema.
set -e
export PGPASSWORD=${POSTGRES_PASSWORD:-postgres}
P="psql -v ON_ERROR_STOP=1 -h postgres -U postgres"
$P -d postgres <<SQL
DO \$\$ BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='offboarding_owner') THEN CREATE ROLE offboarding_owner LOGIN CREATEDB PASSWORD 'offboarding-owner-pw'; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='offboarding_retention') THEN CREATE ROLE offboarding_retention LOGIN PASSWORD 'offboarding-retention-pw'; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='offboarding') THEN CREATE ROLE offboarding LOGIN; END IF;
END \$\$;
ALTER ROLE offboarding LOGIN PASSWORD 'offboarding-app-pw' CONNECTION LIMIT 40;
SQL
$P -d postgres -tc "SELECT 1 FROM pg_database WHERE datname='offboarding'" | grep -q 1 || $P -d postgres -c "CREATE DATABASE offboarding"
$P -d postgres -c "ALTER DATABASE offboarding OWNER TO offboarding_owner"
$P -d offboarding <<SQL
ALTER SCHEMA public OWNER TO offboarding_owner;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
SQL
echo "offboarding database roles ready"
