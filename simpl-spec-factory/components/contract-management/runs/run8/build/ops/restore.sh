#!/usr/bin/env bash
# Restore of a backup made by ops/backup.sh (Q4). Stops both services, restores both databases and the document
# bucket, starts the services again and waits for health.
#   ./ops/restore.sh <backup-dir>
set -euo pipefail
cd "$(dirname "$0")/.."
SOURCE=${1:?usage: ops/restore.sh <backup-dir>}
DB_USER=$(grep -E '^DB_USER=' test.env | cut -d= -f2-)
( cd "$SOURCE" && shasum -a 256 -c SHA256SUMS )
COMPOSE=(docker compose --env-file test.env -f docker-compose.yml)
"${COMPOSE[@]}" stop contract-manager contract-ui
for db in contract_manager contract_ui; do
  "${COMPOSE[@]}" exec -T postgres pg_restore -U "$DB_USER" -d "$db" --clean --if-exists < "$SOURCE/$db.dump"
done
if [ -d "$SOURCE/minio-documents" ]; then
  "${COMPOSE[@]}" cp "$SOURCE/minio-documents/." minio:/data/contract-clause-documents
  "${COMPOSE[@]}" restart minio >/dev/null
fi
"${COMPOSE[@]}" up -d --wait contract-ui contract-manager
echo "restored from $SOURCE"
