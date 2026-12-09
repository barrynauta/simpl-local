#!/usr/bin/env bash
# Smoke test of the finish line: health within 60 s (E123), 201 COMPLETED, 403 for other1, 401 without a token.
set -euo pipefail
API=${API:-http://localhost:8486/v1}
MGMT=${MGMT:-http://localhost:8487}
KC=${KC:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}
fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }
for i in $(seq 1 60); do
  curl -fs "$MGMT/health/readiness" >/dev/null && break
  [ "$i" = 60 ] && fail "backend not healthy within 60 s"
  sleep 1
done
token() { curl -fs "$KC" -d grant_type=password -d client_id=offboarding-tests -d username="$1" -d password="$1-pw" | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])'; }
OP=$(token operator1) || fail "no token for operator1"
OT=$(token other1) || fail "no token for other1"
PID="5a0e0000-$(python3 -c 'import uuid;u=str(uuid.uuid4());print(u[9:])')"
BODY='{"reason":"Smoke test off-boarding of a participant that has left."}'
code=$(curl -s -o /tmp/offb5-smoke.json -w '%{http_code}' -X POST "$API/participants/$PID/offboardings" -H "Authorization: Bearer $OP" -H 'Content-Type: application/json' -d "$BODY")
[ "$code" = 201 ] || { cat /tmp/offb5-smoke.json; fail "operator1 got $code, want 201"; }
grep -q '"COMPLETED"' /tmp/offb5-smoke.json || { cat /tmp/offb5-smoke.json; fail "result not COMPLETED"; }
PID2="5a0e0000-$(python3 -c 'import uuid;u=str(uuid.uuid4());print(u[9:])')"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/participants/$PID2/offboardings" -H "Authorization: Bearer $OT" -H 'Content-Type: application/json' -d "$BODY")
[ "$code" = 403 ] || fail "other1 got $code, want 403"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/participants/$PID2/offboardings" -H 'Content-Type: application/json' -d "$BODY")
[ "$code" = 401 ] || fail "no token got $code, want 401"
echo "SMOKE OK ($PID COMPLETED, 403, 401)"
