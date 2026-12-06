#!/usr/bin/env bash
# Smoke test of the finished stack (finish line). Exits non-zero on the first failure.
set -euo pipefail
API=${API_URL:-http://localhost:8486}
TOKEN_URL=${TOKEN_URL:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}
CLIENT=${TOKEN_CLIENT:-offboarding-tests}

token() {
  curl -fsS -X POST "$TOKEN_URL" -d grant_type=password -d client_id="$CLIENT" -d username="$1" -d password="$1-pw" \
    | sed -E 's/.*"access_token":"([^"]+)".*/\1/'
}

PID="5a0e0000-$(uuidgen | tr 'A-Z' 'a-z' | cut -c10-)"
BODY='{"reason":"Smoke test of the off-boarding of a participant"}'
URL="$API/v1/participants/$PID/offboardings"
OP=$(token operator1)
OTHER=$(token other1)

fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }

OUT=$(curl -sS -o /tmp/offb-smoke.json -w '%{http_code}' -X POST "$URL" -H "Authorization: Bearer $OP" -H 'Content-Type: application/json' -d "$BODY")
[ "$OUT" = "201" ] || fail "operator1 expected 201, got $OUT: $(cat /tmp/offb-smoke.json)"
grep -q '"result":"COMPLETED"' /tmp/offb-smoke.json || fail "result is not COMPLETED: $(cat /tmp/offb-smoke.json)"
echo "ok 201 COMPLETED for $PID"

PID2="5a0e0000-$(uuidgen | tr 'A-Z' 'a-z' | cut -c10-)"
URL2="$API/v1/participants/$PID2/offboardings"
OUT=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$URL2" -H "Authorization: Bearer $OTHER" -H 'Content-Type: application/json' -d "$BODY")
[ "$OUT" = "403" ] || fail "other1 expected 403, got $OUT"
echo "ok 403 for other1"

OUT=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$URL2" -H 'Content-Type: application/json' -d "$BODY")
[ "$OUT" = "401" ] || fail "no token expected 401, got $OUT"
echo "ok 401 without token"
echo "SMOKE PASSED"
