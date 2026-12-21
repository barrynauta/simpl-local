#!/usr/bin/env bash
# Q4 restore test: restore the latest (or given) backup into EMPTY databases and read back a usage contract
# and a contract clause document's metadata. The running databases are not touched.
set -euo pipefail
cd "$(dirname "$0")/.."
DIR="${1:-$(ls -d backups/*/ | sort | tail -1)}"
C="docker compose"
psql() { $C exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 -tA "$@"; }
for db in contract_manager contract_ui; do
  psql -c "DROP DATABASE IF EXISTS ${db}_restore" >/dev/null
  psql -c "CREATE DATABASE ${db}_restore" >/dev/null
  $C exec -T postgres pg_restore -U postgres --no-owner -d "${db}_restore" < "$DIR/$db.dump"
done
uc=$(psql -d contract_manager_restore -c "SELECT contract_negotiation_id || ' ' || establishment_status FROM usage_contract ORDER BY last_updated_date DESC LIMIT 1")
doc=$(psql -d contract_manager_restore -c "SELECT document_id || ' ' || document_name || ' ' || hash FROM contract_clause_document ORDER BY created_date DESC LIMIT 1")
offers=$(psql -d contract_ui_restore -c "SELECT count(*) FROM contract_offer")
echo "restored usage contract: ${uc:-none}"
echo "restored document metadata: ${doc:-none}"
echo "restored offers: $offers"
tar -tf "$DIR/minio.tar" | grep -c . | xargs echo "MinIO copy entries:"
for db in contract_manager contract_ui; do psql -c "DROP DATABASE ${db}_restore" >/dev/null; done
[ -n "$uc" ] && [ -n "$doc" ] && echo "RESTORE OK" || { echo "RESTORE FAILED: usage contract or document metadata missing"; exit 1; }
