#!/usr/bin/env bash
# Q3: backs up the domebridge database, restores it next to the original and compares every table.
# An order is kept waiting on purpose, so that there is a work item to compare.
set -euo pipefail
FAULTS=http://localhost:8690/__admin/stub/faults
pg() { docker exec -i dome-factory-run1-postgres-1 "$@"; }
sql() { pg psql -U domebridge -d "$1" -At -c "$2"; }
TOKEN=$(curl -sS http://localhost:8693/realms/simpl/protocol/openid-connect/token -d grant_type=password \
  -d client_id=dome-tests -d username=publisher1 -d password=publisher1-pw | python3 -I -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')  # gitleaks:allow (password of the local test realm user)
clean() { curl -sS -X DELETE "$FAULTS" >/dev/null; sql postgres 'DROP DATABASE IF EXISTS domebridge_restored' >/dev/null; }
trap clean EXIT
curl -sS -o /dev/null -H 'Content-Type: application/json' -d '{"operation":"any","count":-1,"status":503}' "$FAULTS"
curl -sS -o /dev/null -w 'order %{http_code}\n' -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d "{\"aiServiceId\":\"restore-$(date +%s)\",\"aiServiceVersion\":\"1.0\",\"description\":{\"name\":\"n\",\"description\":\"d\",\"category\":\"AI\"}}" \
  http://localhost:8696/domeBridge/v1/offerings
docker stop dome-factory-run1-bridge-1 >/dev/null   # nothing changes while the two are compared
sql postgres 'DROP DATABASE IF EXISTS domebridge_restored' >/dev/null
sql postgres 'CREATE DATABASE domebridge_restored' >/dev/null
pg pg_dump -U domebridge -Fc domebridge | pg pg_restore -U domebridge --exit-on-error -d domebridge_restored
status=0
for table in $(sql domebridge "SELECT tablename FROM pg_tables WHERE schemaname = 'public' ORDER BY 1"); do
  query="SELECT count(*) || ' rows ' || coalesce(md5(string_agg(t::text, '|' ORDER BY t::text)), '') FROM $table t"
  before=$(sql domebridge "$query"); after=$(sql domebridge_restored "$query")
  [ "$before" = "$after" ] && echo "same    $table: $before" || { echo "DIFFERS $table: $before / $after"; status=1; }
done
curl -sS -X DELETE "$FAULTS" >/dev/null
bash "$(dirname "$0")/../stack.sh" bridge-start >/dev/null 2>&1
exit $status
