#!/usr/bin/env bash
# Q4 restore test: dump the Contract Manager database, restore it into an empty database,
# read back a usage contract and the metadata of a Contract Clause document, then drop the copy.
# Usage: bash tools/backup-restore.sh   (stack running, from the work directory)
set -euo pipefail
cd "$(dirname "$0")/.."
DUMP=$(mktemp -d)/contract_manager.dump
psql() { docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres "$@"; }

echo "1. full backup (pg_dump, custom format)"
docker compose exec -T postgres pg_dump -U postgres -Fc contract_manager > "$DUMP"
ls -l "$DUMP" | awk '{print "   size " $5 " bytes"}'

echo "2. restore into an empty database"
psql -q -c "DROP DATABASE IF EXISTS restore_check" -c "CREATE DATABASE restore_check"
docker compose exec -T postgres pg_restore -U postgres -d restore_check --no-owner < "$DUMP"

echo "3. read back"
SRC=$(psql -d contract_manager -Atc "SELECT count(*) || '/' || coalesce(max(contract_negotiation_id), '-') FROM usage_contract")
DST=$(psql -d restore_check -Atc "SELECT count(*) || '/' || coalesce(max(contract_negotiation_id), '-') FROM usage_contract")
DOC_SRC=$(psql -d contract_manager -Atc "SELECT count(*) || '/' || coalesce(max(hash), '-') FROM contract_clause_document")
DOC_DST=$(psql -d restore_check -Atc "SELECT count(*) || '/' || coalesce(max(hash), '-') FROM contract_clause_document")
echo "   usage contracts  source $SRC  restored $DST"
echo "   clause documents source $DOC_SRC  restored $DOC_DST"
psql -q -c "DROP DATABASE restore_check"
rm -f "$DUMP"
if [[ "$SRC" == "$DST" && "$DOC_SRC" == "$DOC_DST" ]]; then echo "restore check: OK"; else echo "restore check: MISMATCH"; exit 1; fi
