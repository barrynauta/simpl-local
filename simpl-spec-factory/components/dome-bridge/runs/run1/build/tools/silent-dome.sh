#!/usr/bin/env bash
# DOME-R25: how long a search takes when DOME does not answer. The limit is 10.5 seconds.
set -euo pipefail
FAULTS=http://localhost:8690/__admin/stub/faults
TOKEN=$(curl -sS http://localhost:8693/realms/simpl/protocol/openid-connect/token -d grant_type=password \
  -d client_id=dome-tests -d username=qma1 -d password=qma1-pw | python3 -I -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')
trap 'curl -sS -X DELETE "$FAULTS" >/dev/null' EXIT
curl -sS -o /dev/null -H 'Content-Type: application/json' -d '{"operation":"search","count":-1,"delayMs":15000}' "$FAULTS"
curl -sS -w '\nstatus %{http_code} after %{time_total} s\n' -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"text":"translation"}' http://localhost:8696/domeBridge/v1/searches
