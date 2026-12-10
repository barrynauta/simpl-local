#!/usr/bin/env bash
# Smoke test of the running Offboarding stack (build.yaml finish line, E119, E123).
# Usage: ./smoke.sh            run the smoke calls once
#        ./smoke.sh --recreate also recreate the agents container and run them again
set -uo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
API=${API_URL:-http://localhost:8486}
MGMT=${MANAGEMENT_URL:-http://localhost:8487}
TOKEN_URL=${TOKEN_URL:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}
CLIENT=${TOKEN_CLIENT:-offboarding-tests}
REASON="Smoke test: participant asked to leave the data space, case SMOKE-$(date +%s)."
FAIL=0

check() { # name expected actual
  if [[ "$2" == "$3" ]]; then echo "PASS $1 ($3)"; else echo "FAIL $1: expected $2, got $3"; FAIL=1; fi
}

token() {
  curl -fsS -X POST "$TOKEN_URL" -d grant_type=password -d client_id="$CLIENT" -d username="$1" -d password="$1-pw" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
}

healthy_within_60s() {
  for _ in $(seq 1 60); do
    if curl -fsS "$MGMT/health/readiness" >/dev/null 2>&1; then echo "PASS backend ready"; return 0; fi
    sleep 1
  done
  echo "FAIL backend not ready within 60 s"; FAIL=1
}

run_once() {
  healthy_within_60s
  local pid="5a0e0000-$(python3 -c 'import uuid; print(str(uuid.uuid4())[9:])')"
  local url="$API/v1/participants/$pid/offboardings"
  local body
  body=$(python3 -c 'import json,sys; print(json.dumps({"reason": sys.argv[1]}))' "$REASON")
  local op other
  op=$(token operator1) || { echo "FAIL no token for operator1"; FAIL=1; return; }
  other=$(token other1) || { echo "FAIL no token for other1"; FAIL=1; return; }

  local out code result
  out=$(curl -sS -o /tmp/offb-smoke.json -w '%{http_code}' -X POST "$url" -H "Authorization: Bearer $op" \
    -H 'Content-Type: application/json' -H 'Accept: application/json' -d "$body")
  code=$out
  result=$(python3 -c 'import json; print(json.load(open("/tmp/offb-smoke.json")).get("result"))' 2>/dev/null)
  check "operator1 off-boards $pid" 201 "$code"
  check "result" COMPLETED "$result"

  local pid2="5a0e0000-$(python3 -c 'import uuid; print(str(uuid.uuid4())[9:])')"
  code=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$pid2/offboardings" \
    -H "Authorization: Bearer $other" -H 'Content-Type: application/json' -d "$body")
  check "other1 is refused" 403 "$code"
  code=$(curl -sS -o /dev/null -w '%{http_code}' -X POST "$API/v1/participants/$pid2/offboardings" \
    -H 'Content-Type: application/json' -d "$body")
  check "no token is refused" 401 "$code"
}

run_once
if [[ "${1:-}" == "--recreate" ]]; then
  echo "recreating the agents container (E119)"
  docker compose --project-name offb-factory-run7 -f docker-compose.yml up -d --force-recreate --wait agents agents-tls >/dev/null
  run_once
fi
[[ $FAIL == 0 ]] && echo "SMOKE OK" || { echo "SMOKE FAILED"; exit 1; }
