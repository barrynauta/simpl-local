#!/usr/bin/env bash
# Restore of the onboarding database from a dump of scripts/backup.sh (decision Q4). Stops the backend, drops and
# recreates the database, restores the dump, starts the backend again.
# Usage: scripts/restore.sh <dump-file>
set -euo pipefail
cd "$(dirname "$0")/.."
DUMP=${1:?usage: scripts/restore.sh <dump-file>}
C=(docker compose -p ob-factory-run1)
"${C[@]}" stop backend
"${C[@]}" exec -T postgres psql -U onboarding -d postgres -v ON_ERROR_STOP=1 \
  -c "DROP DATABASE IF EXISTS onboarding WITH (FORCE)" -c "CREATE DATABASE onboarding OWNER onboarding"
"${C[@]}" exec -T postgres pg_restore -U onboarding -d onboarding --no-owner < "$DUMP"
"${C[@]}" up -d --wait backend
