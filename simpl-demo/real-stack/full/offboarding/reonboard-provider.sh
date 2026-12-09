#!/bin/bash
# Phase 5: onboards a FRESH provider participant (the Off-boarding smoke destroys the provider's membership, so every run needs one). Same as phase 3 does for the consumer:
# real onboarding, key pair, CSR, credential from EJBCA, install in the provider agent (agents-init.sh with FRESH=1), then catalogue/set-ids.sh (D50: the AP participant id changed,
# the EDCs and their adapters are recreated and the Tier 2 gateways restarted; also writes the membership guard map of the EDCs, D64). Plus one Tier 1 user of the participant:
# a user in the REAL Users and Roles of the provider agent whose e-mail is the applicant's (the shim finds it by applicantEmail, plan 5.3 I14), saved in state/agents/prov-user.json.
# About 3 to 4 minutes on this Mac. Prints the new participant id.
set -euo pipefail
cd "$(dirname "$0")/.."
T0=$(date +%s)
FRESH=1 ./agents-init.sh prov
APPL=$(jq -r .applicant state/agents/prov.json); PID=$(jq -r .participantId state/agents/prov.json)
UR=http://localhost:52204/tier1/v2; PW=Prov-user-pw-1
if [ "$(curl -fsS "$UR/users?email=$APPL" | jq '.items|length')" = 0 ]; then
  curl -fsS -o /dev/null -X POST -H 'Content-Type: application/json' "$UR/users" \
    -d "{\"username\":\"$APPL\",\"email\":\"$APPL\",\"firstName\":\"Prov\",\"lastName\":\"Applicant\",\"enabled\":true,\"roles\":[\"SIMPL_USER\"],\"password\":\"$PW\"}"
fi
UID_=$(curl -fsS "$UR/users?email=$APPL" | jq -r '.items[0].id')
jq -n --arg e "$APPL" --arg p "$PW" --arg i "$UID_" --arg pid "$PID" '{email:$e,password:$p,userId:$i,participantId:$pid}' > state/agents/prov-user.json
./catalogue/set-ids.sh
echo "fresh provider participant $PID, Tier 1 user $APPL ($UID_), took $(( $(date +%s) - T0 )) s"
