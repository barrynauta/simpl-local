#!/usr/bin/env bash
# Smoke test of the finish line: main flow 201 COMPLETED, other1 gets 403, no token gets 401.
set -euo pipefail
API=${API_URL:-http://localhost:8486}
TOKEN_URL=${TOKEN_URL:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}
token() { curl -sf -d grant_type=password -d client_id=offboarding-tests --data-urlencode "username=$1" \
  --data-urlencode "password=$1-pw" "$TOKEN_URL" | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])'; }
PID="5a0e0000-$(python3 -c 'import uuid;print(str(uuid.uuid4())[9:])')"
BODY='{"reason":"Smoke test of the off-boarding main flow."}'
fail=0
OP=$(token operator1)
out=$(curl -s -o /tmp/smoke-body.json -w '%{http_code}' -X POST "$API/v1/participants/$PID/offboardings" \
  -H "Authorization: Bearer $OP" -H 'Content-Type: application/json' -d "$BODY")
result=$(python3 -c 'import json;print(json.load(open("/tmp/smoke-body.json")).get("result"))' 2>/dev/null || echo none)
echo "main flow: HTTP $out result $result (participant $PID)"
[ "$out" = 201 ] && [ "$result" = COMPLETED ] || fail=1
O1=$(token other1)
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/5a0e0000-$(python3 -c 'import uuid;print(str(uuid.uuid4())[9:])')/offboardings" \
  -H "Authorization: Bearer $O1" -H 'Content-Type: application/json' -d "$BODY")
echo "other1 (no IATTR_M): HTTP $code"; [ "$code" = 403 ] || fail=1
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$PID/offboardings" -H 'Content-Type: application/json' -d "$BODY")
echo "no token: HTTP $code"; [ "$code" = 401 ] || fail=1
[ $fail = 0 ] && echo "SMOKE PASSED" || { echo "SMOKE FAILED"; exit 1; }
