#!/usr/bin/env bash
# Smoke test against the finished stack (build.yaml finish_line). Exits non-zero on failure.
set -euo pipefail

API="${API_URL:-http://localhost:8486}"
TOKEN_URL="${TOKEN_URL:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}"

token() {
  local username="$1"
  curl -fsS -X POST "$TOKEN_URL" \
    -d "client_id=offboarding-tests" -d "grant_type=password" \
    -d "username=$username" -d "password=$username-pw" \
    | python3 -c 'import sys,json; print(json.load(sys.stdin)["access_token"])'
}

PID="5a0e0000-0000-0000-0000-$(python3 -c 'import uuid; print(uuid.uuid4().hex[:12])')"
REASON="Smoke test off-boarding of a participant that has no active contracts, no active resource descriptions and one credential. Case SMOKE-$(date +%s)."

OP1=$(token operator1)
OTHER=$(token other1)

# 1. operator1 (IATTR_M) off-boards: expect 201 COMPLETED.
resp=$(curl -sS -w '\n%{http_code}' -X POST "$API/v1/participants/$PID/offboardings" \
  -H "Authorization: Bearer $OP1" -H "Content-Type: application/json" \
  -d "$(python3 -c 'import json,sys; print(json.dumps({"reason": sys.argv[1]}))' "$REASON")")
code=$(echo "$resp" | tail -1)
body=$(echo "$resp" | sed '$d')
if [ "$code" != "201" ]; then
  echo "FAIL: expected 201, got $code: $body" >&2
  exit 1
fi
result=$(echo "$body" | python3 -c 'import sys,json; print(json.load(sys.stdin)["result"])')
if [ "$result" != "COMPLETED" ]; then
  echo "FAIL: expected result COMPLETED, got $result" >&2
  exit 1
fi
echo "ok: operator1 off-boarding -> 201 $result"

# 2. other1 (SD_PUBLISHER, no IATTR_M) -> 403.
code=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$PID/offboardings" \
  -H "Authorization: Bearer $OTHER" -H "Content-Type: application/json" \
  -d "$(python3 -c 'import json,sys; print(json.dumps({"reason": sys.argv[1]}))' "$REASON")")
if [ "$code" != "403" ]; then
  echo "FAIL: expected 403 for other1, got $code" >&2
  exit 1
fi
echo "ok: other1 -> 403"

# 3. No token -> 401.
code=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$PID/offboardings" \
  -H "Content-Type: application/json" \
  -d "$(python3 -c 'import json,sys; print(json.dumps({"reason": sys.argv[1]}))' "$REASON")")
if [ "$code" != "401" ]; then
  echo "FAIL: expected 401 without token, got $code" >&2
  exit 1
fi
echo "ok: no token -> 401"

echo "smoke ok"
