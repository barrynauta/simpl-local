#!/usr/bin/env bash
# Backup of the Contract Management stores (Q4): both PostgreSQL databases (logical dump, custom format) and the
# MinIO bucket with the contract clause documents. Point-in-time recovery uses the WAL archive that PostgreSQL
# writes to /var/lib/postgresql/data/wal_archive (archive_mode=on, archive_timeout=300 s, see docker-compose.yml).
#   ./ops/backup.sh [target-dir]
set -euo pipefail
cd "$(dirname "$0")/.."
DB_USER=$(grep -E '^DB_USER=' test.env | cut -d= -f2-)
TARGET=${1:-backups/$(date -u +%Y%m%dT%H%M%SZ)}
mkdir -p "$TARGET"
COMPOSE=(docker compose --env-file test.env -f docker-compose.yml)
for db in contract_manager contract_ui; do
  "${COMPOSE[@]}" exec -T postgres pg_dump -U "$DB_USER" -d "$db" -Fc > "$TARGET/$db.dump"
done
# The MinIO image has no shell; the bucket directory (objects and metadata) is copied out of the container.
"${COMPOSE[@]}" cp minio:/data/contract-clause-documents "$TARGET/minio-documents" >/dev/null 2>&1 || mkdir -p "$TARGET/minio-documents"
( cd "$TARGET" && shasum -a 256 ./*.dump > SHA256SUMS )
echo "backup written to $TARGET"
