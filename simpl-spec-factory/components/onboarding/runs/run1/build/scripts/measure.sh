#!/usr/bin/env bash
# Short latency measurement against the running stack (not a load test; see QUALITY.md).
# Per operation: N calls, sequential (1 user) and then 10 in parallel; prints p50, p95, p99 in ms and the error count.
# Needs curl, jq, python3. Usage: scripts/measure.sh [N]
set -euo pipefail
N=${1:-200}
API=http://localhost:8396
KC=http://localhost:8393/realms/simpl/protocol/openid-connect/token
tok() { curl -s -X POST "$KC" -d grant_type=password -d client_id=onboarding-tests -d "username=$1" -d "password=$1-pw" | jq -r .access_token; }
M=$(tok manager1); A=$(tok applicant1); N1=$(tok notary1)
REQ=$(curl -s -H "Authorization: Bearer $A" "$API/v1/onboardingRequests?size=1" | jq -r '.content[0].id // empty')
TPL=$(curl -s -H "Authorization: Bearer $M" "$API/v1/onboardingProcedureTemplates" | jq -r '.[0].id // empty')

stats() {
  python3 -c '
import sys
rows=[l.split() for l in sys.stdin if l.strip()]
t=sorted(float(r[1])*1000 for r in rows); err=sum(1 for r in rows if r[0].startswith(("5","0")))
p=lambda q: t[min(len(t)-1,int(q*len(t)))]
print(f"n={len(t)} p50={p(.5):.1f} p95={p(.95):.1f} p99={p(.99):.1f} ms errors(5xx or no answer)={err}")'
}

run() { # name token path parallel
  local name=$1 token=$2 path=$3 par=$4
  printf '%-38s par=%-2s ' "$name" "$par"
  seq "$N" | xargs -P "$par" -I{} curl -s -o /dev/null -w '%{http_code} %{time_total}\n' \
    -H "Authorization: Bearer $token" "$API$path" | stats
}

for par in 1 10; do
  run "GET /v1/participantTypes" "$M" /v1/participantTypes "$par"
  run "GET /v1/mimeTypes (page 0, size 50)" "$M" "/v1/mimeTypes?size=50" "$par"
  [ -n "$TPL" ] && run "GET /v1/onboardingProcedureTemplates/{id}" "$M" "/v1/onboardingProcedureTemplates/$TPL" "$par"
  run "GET /v1/onboardingRequests (notary, 50)" "$N1" "/v1/onboardingRequests?size=50" "$par"
  [ -n "$REQ" ] && run "GET /v1/onboardingRequests/{id}" "$A" "/v1/onboardingRequests/$REQ" "$par"
done
