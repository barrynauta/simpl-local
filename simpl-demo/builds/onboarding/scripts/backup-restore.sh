#!/usr/bin/env bash
# Backup and restore of the Onboarding store (decision Q4, rule NFR-06).
#   backup [file]        logical dump of the onboarding database (custom format) to file
#   restore <file>       drop and recreate the database from a dump; stop the backends first
#   test                 the Q4 restore test: dump, drop, restore, then compare the request count and the
#                        documents of one request before and after
# Production keeps a daily dump for 30 days outside the database host; this script is the mechanism.
set -euo pipefail
cd "$(dirname "$0")/.."
PG="${PG_CONTAINER:-ob-factory-run3-postgres-1}"
psql() { docker exec -i "$PG" psql -U onboarding -d "${2:-onboarding}" -At -c "$1"; }

backup() {
  local file="${1:-backups/onboarding-$(date -u +%Y%m%dT%H%M%SZ).dump}"
  mkdir -p "$(dirname "$file")"
  docker exec "$PG" pg_dump -U onboarding -d onboarding -Fc > "$file"
  echo "$file"
}

restore() {
  local file="$1"
  psql "DROP DATABASE IF EXISTS onboarding WITH (FORCE)" postgres
  psql "CREATE DATABASE onboarding OWNER onboarding" postgres
  docker exec -i "$PG" pg_restore -U onboarding -d onboarding --no-owner < "$file"
}

fingerprint() {
  psql "SELECT (SELECT count(*) FROM onboarding_request) || ':' ||
        coalesce((SELECT string_agg(coalesce(content_hash, '-'), ',' ORDER BY id) FROM request_document
                  WHERE request_id = (SELECT id FROM onboarding_request ORDER BY created_at LIMIT 1)), '')"
}

case "${1:-}" in
  backup) backup "${2:-}" ;;
  restore) restore "$2" ;;
  test)
    before=$(fingerprint)
    file=$(backup "backups/restore-test.dump")
    compose() { docker compose -f compose.yaml "$@"; }
    compose stop backend backend-eidas-off >/dev/null
    restore "$file"
    after=$(fingerprint)
    compose start backend backend-eidas-off >/dev/null
    rm -f "$file"
    if [[ "$before" == "$after" ]]; then
      echo "restore test passed (${before%%:*} requests, documents of the first request match)"
    else
      echo "restore test FAILED: before=$before after=$after" >&2
      exit 1
    fi
    ;;
  *) echo "usage: $0 backup [file] | restore <file> | test" >&2; exit 2 ;;
esac
