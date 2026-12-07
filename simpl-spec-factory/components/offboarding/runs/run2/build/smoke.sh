#!/usr/bin/env bash
# Smoke test of the running stack: 201 COMPLETED for a fresh smoke participant, 403 for other1, 401 without token.
set -euo pipefail
API=${API_URL:-http://localhost:8486/v1}
KC=${KEYCLOAK_URL:-http://localhost:8483}
token() {
  curl -sf -X POST "$KC/realms/simpl/protocol/openid-connect/token" \
    --data-urlencode grant_type=password --data-urlencode client_id=offboarding-tests \
    --data-urlencode "username=$1" --data-urlencode "password=$1-pw" | python3 -c 'import json,sys;print(json.load(sys.stdin)["access_token"])'
}
new_id() { printf '5a0e0000-%s' "$(python3 -c 'import uuid;print(str(uuid.uuid4())[9:])')"; }
BODY='{"reason":"Smoke test: participant left the data space"}'
fail=0
check() { if [ "$2" = "$3" ]; then echo "PASS $1 ($2)"; else echo "FAIL $1: expected $3, got $2"; fail=1; fi; }

PID=$(new_id)
OP=$(token operator1)
OUT=$(mktemp)
code=$(curl -s -o "$OUT" -w '%{http_code}' -X POST "$API/participants/$PID/offboardings" \
  -H "Authorization: Bearer $OP" -H 'Content-Type: application/json' -H 'Accept: application/json' -d "$BODY")
check "operator1 offboards $PID" "$code" 201
result=$(python3 -c 'import json,sys;print(json.load(open(sys.argv[1])).get("result"))' "$OUT" 2>/dev/null || echo none)
check "result" "$result" COMPLETED
[ "$fail" = 0 ] || cat "$OUT"; echo

PID2=$(new_id)
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/participants/$PID2/offboardings" \
  -H "Authorization: Bearer $(token other1)" -H 'Content-Type: application/json' -d "$BODY")
check "other1 is refused" "$code" 403
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/participants/$PID2/offboardings" \
  -H 'Content-Type: application/json' -d "$BODY")
check "no token is refused" "$code" 401
rm -f "$OUT"
exit $fail
