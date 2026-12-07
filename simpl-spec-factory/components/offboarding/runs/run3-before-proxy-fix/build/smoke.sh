#!/bin/bash
# Smoke test of the finish line: main flow, no token 401, a user without IATTR_M 403.
set -uo pipefail
API="${API_URL:-http://localhost:8486}"
TOKEN_URL="${TOKEN_URL:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}"
fail=0
token() {
  curl -s -X POST "$TOKEN_URL" -d grant_type=password -d client_id=offboarding-tests \
    --data-urlencode "username=$1" --data-urlencode "password=$1-pw" | python3 -c 'import sys,json;print(json.load(sys.stdin)["access_token"])'
}
check() { if [ "$2" = "$3" ]; then echo "PASS $1 ($3)"; else echo "FAIL $1: expected $2, got $3"; fail=1; fi; }
PID="5a0e0000-$(python3 -c 'import uuid;print(str(uuid.uuid4())[9:])')"
BODY='{"reason":"Smoke test of the off-boarding flow, case SMOKE-1."}'
OP=$(token operator1)
OTHER=$(token other1)
out=$(curl -s -w '\n%{http_code}' -X POST "$API/v1/participants/$PID/offboardings" -H "Authorization: Bearer $OP" \
  -H 'Content-Type: application/json' -d "$BODY")
code=$(echo "$out" | tail -1); body=$(echo "$out" | sed '$d')
check "offboardParticipant as operator1" 201 "$code"
result=$(echo "$body" | python3 -c 'import sys,json;d=json.load(sys.stdin);print(d.get("result"),d["participant"]["status"],d.get("revokedCredentials"),d.get("disabledAccounts"))' 2>/dev/null)
check "result" "COMPLETED OFFBOARDED 1 1" "$result"
[ "$result" = "COMPLETED OFFBOARDED 1 1" ] || echo "$body"
PID2="5a0e0000-$(python3 -c 'import uuid;print(str(uuid.uuid4())[9:])')"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$PID2/offboardings" \
  -H "Authorization: Bearer $OTHER" -H 'Content-Type: application/json' -d "$BODY")
check "offboardParticipant as other1" 403 "$code"
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$PID2/offboardings" \
  -H 'Content-Type: application/json' -d "$BODY")
check "offboardParticipant without token" 401 "$code"
exit $fail
