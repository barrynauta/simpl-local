#!/usr/bin/env bash
# Smoke test of the running stack: token, a full off-boarding, read back, e-mail relayed, health, metrics, UI,
# two off-boardings on the same agent host (E124), and again after the agents container is recreated (E119).
set -euo pipefail
cd "$(dirname "$0")"
API=http://localhost:8486/v1
MGMT=http://localhost:8487
fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }
json() { python3 -c "import json,sys; d=json.load(sys.stdin); print(eval('d'+sys.argv[1]))" "$1"; }

token=$(curl -sf -d grant_type=password -d client_id=offboarding-tests -d username=operator1 -d password=operator1-pw \
  http://localhost:8483/realms/simpl/protocol/openid-connect/token | json "['access_token']") || fail "no token"

offboard() {
  local p=$1 out code
  out=$(mktemp)
  code=$(curl -s -o "$out" -w '%{http_code}' -X POST "$API/participants/$p/offboardings" \
    -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
    -d '{"reason":"Smoke test of the Offboarding stack, case SMOKE-1."}')
  [ "$code" = 201 ] || fail "offboard $p answered $code: $(cat "$out")"
  [ "$(json "['result']" <"$out")" = COMPLETED ] || fail "offboard $p result: $(cat "$out")"
  json "['id']" <"$out"
  rm -f "$out"
}

rand() { python3 -c "import uuid; print(uuid.uuid4().hex[:12])"; }
p1="5a0e0000-0000-4000-8000-$(rand)"
id=$(offboard "$p1")
echo "off-boarding $id of $p1: COMPLETED"
curl -sf -H "Authorization: Bearer $token" "$API/participants/$p1/offboardings/$id" >/dev/null || fail "read back"
for _ in $(seq 1 15); do
  n=$(curl -sf -H "Authorization: Bearer $token" "$API/participants/$p1/offboardings/$id" | json "['notification']")
  [ "$n" = SENT ] && break
  sleep 1
done
[ "$n" = SENT ] || fail "e-mail not relayed (notification $n)"
echo "e-mail relayed to Kafka"
[ "$(curl -s -o /dev/null -w '%{http_code}' "$API/participants/$p1/offboardings/$id")" = 401 ] || fail "no 401"
# The credential id fixture lives on the agents WireMock (build.yaml: agents_admin 8481), and on stubs too.
for port in 8481 8480; do
  for host in agent-01.example agent-60.example agent-default.example; do
    cid=$(curl -sf "http://localhost:$port/test-fixtures/agent-credential-id/$host") || fail "no fixture for $host on $port"
    [ "${cid:0:1}" = z ] || fail "fixture for $host on $port is not a credential id: $cid"
  done
done
curl -sf "$MGMT/health/liveness" >/dev/null || fail "liveness"
curl -sf "$MGMT/health/readiness" >/dev/null || fail "readiness"
metrics=$(curl -sf "$MGMT/metrics") || fail "metrics"
grep -q offboarding_attempts_total <<<"$metrics" || fail "metrics content"
openapi=$(curl -sf "$API/openapi.yaml") || fail "openapi"
grep -q offboardParticipant <<<"$openapi" || fail "openapi content"
curl -sf http://localhost:4733/healthz >/dev/null || fail "ui health"
page=$(curl -sf http://localhost:4733/) || fail "ui page"
grep -qi "<html" <<<"$page" || fail "ui page content"
start=$(date +%s)
docker restart offb-factory-run8-backend-1 >/dev/null
until [ "$(docker inspect -f '{{.State.Health.Status}}' offb-factory-run8-backend-1)" = healthy ]; do
  [ $(( $(date +%s) - start )) -le 60 ] || fail "backend not healthy within 60 s of a restart"
  sleep 1
done
echo "backend healthy $(( $(date +%s) - start )) s after a restart"
[ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8484/v1/participants/$p1/offboardings)" = 401 ] \
  || fail "backend-short"
offboard "5a0e0000-0000-4000-8000-$(rand)" >/dev/null
echo "second off-boarding on the same agent host: COMPLETED"
for name in POSTGRES_PASSWORD OFFBOARDING_DB_PASSWORD OFFBOARDING_DB_OWNER_PASSWORD OFFBOARDING_DB_RETENTION_PASSWORD \
  OFFBOARDING_CLIENT_SECRET KEYCLOAK_ADMIN_PASSWORD; do export "$name=unused"; done
docker compose -f stack/docker-compose.yml -p offb-factory-run8 up -d --no-deps --force-recreate --wait agents >/dev/null 2>&1 \
  || fail "recreate agents"
offboard "5a0e0000-0000-4000-8000-$(rand)" >/dev/null
echo "off-boarding after the agents container was recreated: COMPLETED"
echo "SMOKE OK"
