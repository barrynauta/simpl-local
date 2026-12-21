#!/usr/bin/env bash
# Q4 backup: a full logical dump of both PostgreSQL databases (WAL archiving runs continuously in the
# postgres container) and a copy of the MinIO data (the bucket also has versioning). Schedule daily.
set -euo pipefail
cd "$(dirname "$0")/.."
OUT="${1:-backups/$(date -u +%Y%m%dT%H%M%SZ)}"
mkdir -p "$OUT"
C="docker compose"
for db in contract_manager contract_ui; do
  $C exec -T postgres pg_dump -U postgres -Fc "$db" > "$OUT/$db.dump"
done
docker run --rm -v cm-factory-run4_miniodata:/minio:ro --entrypoint tar postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93 -C /minio -cf - . > "$OUT/minio.tar"
ls -l "$OUT"
echo "BACKUP OK $OUT"
