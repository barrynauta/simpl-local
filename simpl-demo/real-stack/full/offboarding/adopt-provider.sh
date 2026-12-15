#!/bin/bash
# For the video (demo/record_full.py): the provider was onboarded and given its credential through the UIs; this does the rest off screen, as
# agents-init.sh and reonboard-provider.sh do it after the API flow: identity attributes synchronised in the provider AP, state/agents/prov.json,
# the participant's Tier 1 account at the authority (the applicant in realm onboarding, disabled by the off-boarding), and catalogue/set-ids.sh (EDC ids, D50).
#   usage: offboarding/adopt-provider.sh <participantId> <organization> <applicantEmail>
set -euo pipefail
cd "$(dirname "$0")/.."
PID=$1; ORG=$2; APPL=$3; AP=http://localhost:52205; PW=Simpl-demo-Applicant-1   # APPL_PW of agents-init.sh
curl -fsS -o /dev/null -X POST "$AP/tier1/v2/identityAttributes/synchronize" || echo "identityAttributes/synchronize did not answer 2xx"
for _ in $(seq 1 24); do [ "$(curl -fsS "$AP/tier1/v2/participant" 2>/dev/null | jq -r .id)" = "$PID" ] && break; sleep 5; done
echo "provider agent is participant $(curl -fsS $AP/tier1/v2/participant | jq -c '{id,organization}')"
TPL=$(jq -r .template state/agents/prov.json 2>/dev/null || echo "")
jq -n --arg p "$PID" --arg o "$ORG" --arg a "$APPL" --arg t "$TPL" '{participantId:$p,organization:$o,applicant:$a,template:$t}' > state/agents/prov.json
# The participant's Tier 1 account at the governance authority: the applicant's login in the authority Keycloak realm 'onboarding' (OFFB-10, shim I14).
# The Off-boarding disables this account. It never touches the users of the participant's own agent (review 15 Dec 2026).
kc_admin() { command curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password http://localhost:52180/realms/master/protocol/openid-connect/token | jq -r .access_token; }   # authority Keycloak, debug port
UID_=$(curl -fsS -H "Authorization: Bearer $(kc_admin)" "http://localhost:52180/admin/realms/onboarding/users?username=$APPL&exact=true" | jq -r '.[0].id')
[ -n "$UID_" ] && [ "$UID_" != null ] || { echo "applicant $APPL not found in the onboarding realm"; exit 1; }
jq -n --arg e "$APPL" --arg p "$PW" --arg i "$UID_" --arg pid "$PID" '{email:$e,password:$p,userId:$i,participantId:$pid}' > state/agents/prov-user.json
./catalogue/set-ids.sh
echo "adopted provider $PID ($ORG), Tier 1 account at the authority $APPL ($UID_)"
