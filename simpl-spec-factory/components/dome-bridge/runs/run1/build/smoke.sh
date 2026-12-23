#!/usr/bin/env bash
# Smoke test of the running stack: the finish line of the build, and the main flow end to end.
set -euo pipefail

API=http://localhost:8696/domeBridge/v1
TOKENS=http://localhost:8693/realms/simpl/protocol/openid-connect/token
BAO=http://localhost:8692/v1/secret/data/dome-bridge/smoke-credentials
BODY=$(mktemp)
HEAD=$(mktemp)
trap 'rm -f "$BODY" "$HEAD"' EXIT

fail() { echo "FAIL  $1"; echo "      answer: $(cat "$BODY")"; exit 1; }
field() { python3 -I -c 'import json,sys
v=json.load(open(sys.argv[1]))
for k in sys.argv[2].split("."): v=v[int(k)] if isinstance(v,list) else v.get(k,"")
print(v)' "$BODY" "$1"; }
token() {
  curl -sS "$TOKENS" -d grant_type=password -d client_id=dome-tests -d "username=$1" -d "password=$1-pw" >"$BODY"
  field access_token
}
# call <token> <expected status, or a|b> <method> <path> [body] [curl options]
call() {
  local token=$1 expected=$2 method=$3 path=$4 body=${5:-} status
  shift 4; [ $# -gt 0 ] && shift
  local args=(-sS -o "$BODY" -D "$HEAD" -w '%{http_code}' -X "$method")
  [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
  [ -n "$body" ] && args+=(-H 'Content-Type: application/json' -d "$body")
  status=$(curl "${args[@]}" "$@" "$API$path")
  case "|$expected|" in *"|$status|"*) echo "ok    $method $path $status" ;; *) fail "$method $path gave $status, not $expected" ;; esac
}
etag() { python3 -I -c 'import re,sys; print(re.search(r"(?im)^etag: *(\S+)", open(sys.argv[1]).read()).group(1))' "$HEAD"; }
wait_for() { # <token> <path> <field> <value>
  for _ in $(seq 60); do
    curl -sS -H "Authorization: Bearer $1" "$API$2" >"$BODY"
    [ "$(field "$3")" = "$4" ] && { echo "ok    $2 is $4"; return; }
    sleep 0.5
  done
  fail "$2 did not become $4"
}

FM=$(token fm1); QMA=$(token qma1); PUBLISHER=$(token publisher1); NOROLE=$(token norole1)

echo "Discovery and search"
call "$FM" '200|404' GET /discoveryConfiguration
if grep -q '"version"' "$BODY"; then
  call "$FM" 200 PUT /discoveryConfiguration '{"environment":"sandbox"}' -H "If-Match: $(etag)"
else
  call "$FM" 201 PUT /discoveryConfiguration '{"environment":"sandbox"}'
fi
call "$QMA" 200 POST /searches '{"text":"translation"}'
[ "$(field offerings.0.name)" = "Translation AI" ] || fail "the search did not return the offering of the stub"
echo "ok    the search returns Translation AI"
call "$NOROLE" 403 POST /searches '{"text":"translation"}'
call "" 401 POST /searches '{"text":"translation"}'

echo "Onboarding, publication, withdrawal, deactivation"
curl -sS -o "$BODY" -H 'X-Vault-Token: root' -d '{"data":{"clientId":"energy-ds","clientSecret":"smoke"}}' "$BAO"
call "$FM" '200|404' GET /onboarding
state=$(field state)
case "$state" in ""|404|REJECTED|WITHDRAWN|DEACTIVATED) ;; *) fail "an onboarding in state $state is in the way" ;; esac
call "$FM" 201 POST /onboarding '{"environment":"sandbox","displayName":"Energy data space","contactEmail":"fm@example.test"}'
call "$FM" 200 POST /onboarding/decision '{"decision":"APPROVED","domeReference":"DOME-1"}' -H "If-Match: $(etag)"
call "$FM" 200 PUT /onboarding/publicationConnection '{"credentialsSecretRef":"smoke-credentials"}' -H "If-Match: $(etag)"
SERVICE="smoke-$(date +%s)"
call "$PUBLISHER" 202 POST /offerings "{\"aiServiceId\":\"$SERVICE\",\"aiServiceVersion\":\"1.0\",\"description\":{\"name\":\"Smoke service $SERVICE\",\"description\":\"Made up\",\"category\":\"AI\"}}"
wait_for "$PUBLISHER" "/offerings/$SERVICE" state PUBLISHED
call "$QMA" 200 POST /searches "{\"text\":\"$SERVICE\"}"
[ "$(field total)" = 1 ] || fail "DOME does not hold the published offering"
call "$PUBLISHER" 202 DELETE "/offerings/$SERVICE"
wait_for "$PUBLISHER" "/offerings/$SERVICE" state WITHDRAWN
call "$FM" 200 GET /onboarding
call "$FM" 202 POST /onboarding/deactivation '' -H "If-Match: $(etag)"
wait_for "$FM" /onboarding state DEACTIVATED
echo "Smoke test passed"
