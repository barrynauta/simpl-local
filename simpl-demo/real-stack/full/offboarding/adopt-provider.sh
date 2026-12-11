#!/bin/bash
# For the video (demo/record_full.py): the provider was onboarded and given its credential through the UIs; this does the rest off screen, as
# agents-init.sh and reonboard-provider.sh do it after the API flow: identity attributes synchronised in the provider AP, state/agents/prov.json,
# the participant's Tier 1 user in the provider's Users and Roles (for the off-boarding user disabling), and catalogue/set-ids.sh (EDC ids, D50).
#   usage: offboarding/adopt-provider.sh <participantId> <organization> <applicantEmail>
set -euo pipefail
cd "$(dirname "$0")/.."
PID=$1; ORG=$2; APPL=$3; AP=http://localhost:52205; UR=http://localhost:52204/tier1/v2; PW=Prov-user-pw-1
curl -fsS -o /dev/null -X POST "$AP/tier1/v2/identityAttributes/synchronize" || echo "identityAttributes/synchronize did not answer 2xx"
for _ in $(seq 1 24); do [ "$(curl -fsS "$AP/tier1/v2/participant" 2>/dev/null | jq -r .id)" = "$PID" ] && break; sleep 5; done
echo "provider agent is participant $(curl -fsS $AP/tier1/v2/participant | jq -c '{id,organization}')"
TPL=$(jq -r .template state/agents/prov.json 2>/dev/null || echo "")
jq -n --arg p "$PID" --arg o "$ORG" --arg a "$APPL" --arg t "$TPL" '{participantId:$p,organization:$o,applicant:$a,template:$t}' > state/agents/prov.json
if [ "$(curl -fsS "$UR/users?email=$APPL" | jq '.items|length')" = 0 ]; then
  curl -fsS -o /dev/null -X POST -H 'Content-Type: application/json' "$UR/users" \
    -d "{\"username\":\"$APPL\",\"email\":\"$APPL\",\"firstName\":\"Prov\",\"lastName\":\"Applicant\",\"enabled\":true,\"roles\":[\"SIMPL_USER\"],\"password\":\"$PW\"}"
fi
UID_=$(curl -fsS "$UR/users?email=$APPL" | jq -r '.items[0].id')
jq -n --arg e "$APPL" --arg p "$PW" --arg i "$UID_" --arg pid "$PID" '{email:$e,password:$p,userId:$i,participantId:$pid}' > state/agents/prov-user.json
./catalogue/set-ids.sh
echo "adopted provider $PID ($ORG), Tier 1 user $APPL ($UID_)"
