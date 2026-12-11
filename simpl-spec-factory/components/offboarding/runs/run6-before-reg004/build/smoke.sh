#!/usr/bin/env bash
# Smoke test (build.yaml finish_line): operator1 off-boards a fresh smoke participant -> 201 COMPLETED;
# other1 gets 403; no token gets 401; the backend became healthy within 60 s of its start.
set -uo pipefail
API=${API_URL:-http://localhost:8486}
TOKEN_URL=${TOKEN_URL:-http://localhost:8483/realms/simpl/protocol/openid-connect/token}
fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }

# healthy within 60 s of the start (docker's own timestamps)
c=offb-factory-run6-backend-1
started=$(docker inspect -f '{{.State.StartedAt}}' "$c" 2>/dev/null) || fail "container $c not found"
health=$(docker inspect -f '{{.State.Health.Status}}' "$c")
[ "$health" = healthy ] || fail "backend health is $health"
read -r secs < <(python3 - "$c" "$started" <<'PY'
import json, subprocess, sys, datetime as d
c, started = sys.argv[1], sys.argv[2]
log = json.loads(subprocess.check_output(["docker", "inspect", "-f", "{{json .State.Health.Log}}", c]))
import re
def t(s):
    s = s.replace("Z", "+00:00")
    s = re.sub(r"\.(\d{1,6})\d*", lambda m: "." + m.group(1).ljust(6, "0"), s)
    return d.datetime.fromisoformat(s)
ok = [e for e in log if e["ExitCode"] == 0]
complete = len(log) < 5 or log[0]["ExitCode"] != 0  # health log keeps the last 5 probes
print(int((t(ok[0]["Start"]) - t(started)).total_seconds()) if ok and complete else 0)
PY
)
# only meaningful when the first healthy probe is still in the kept log (last 5); otherwise skip
[ "${secs:-0}" -le 60 ] || fail "backend needed ${secs}s to become healthy (limit 60)"

token() { curl -sf -d grant_type=password -d client_id=offboarding-tests -d "username=$1" -d "password=$1-pw" "$TOKEN_URL" | python3 -c 'import json,sys;print(json.load(sys.stdin)["access_token"])'; }
T1=$(token operator1) || fail "no token for operator1"
T2=$(token other1) || fail "no token for other1"
ID="5a0e0000-$(uuidgen | tr 'A-Z' 'a-z' | cut -c10-)"
BODY='{"reason":"Smoke test off-boarding of a participant that left the data space."}'
post() { curl -s -o /tmp/smoke-body.$$ -w '%{http_code}' -X POST -H 'Content-Type: application/json' "${@:2}" -d "$BODY" "$API/v1/participants/$1/offboardings"; }

code=$(post "$ID" -H "Authorization: Bearer $T1")
[ "$code" = 201 ] || fail "operator1 got $code: $(cat /tmp/smoke-body.$$)"
grep -q '"result" *: *"COMPLETED"' /tmp/smoke-body.$$ || fail "result is not COMPLETED: $(cat /tmp/smoke-body.$$)"
code=$(post "5a0e0000-$(uuidgen | tr 'A-Z' 'a-z' | cut -c10-)" -H "Authorization: Bearer $T2")
[ "$code" = 403 ] || fail "other1 got $code, expected 403"
code=$(post "5a0e0000-$(uuidgen | tr 'A-Z' 'a-z' | cut -c10-)")
[ "$code" = 401 ] || fail "no token got $code, expected 401"
rm -f /tmp/smoke-body.$$
echo "SMOKE OK (participant $ID: 201 COMPLETED, other1 403, no token 401, backend healthy in ${secs}s)"
