#!/bin/bash
# Phase 5: onboards a FRESH provider participant (the Off-boarding smoke destroys the provider's membership, so every run needs one). Same as phase 3 does for the consumer:
# real onboarding, key pair, CSR, credential from EJBCA, install in the provider agent (agents-init.sh with FRESH=1), then catalogue/set-ids.sh (D50: the AP participant id changed,
# the EDCs and their adapters are recreated and the Tier 2 gateways restarted; also writes the membership guard map of the EDCs, D64). Plus the participant's Tier 1 account
# at the authority: the applicant's login in the authority realm onboarding (the shim finds it by applicantEmail, plan 5.3 I14), saved in state/agents/prov-user.json.
# About 3 to 4 minutes on this Mac. Prints the new participant id.
set -euo pipefail
cd "$(dirname "$0")/.."
T0=$(date +%s)
FRESH=1 ./agents-init.sh prov
APPL=$(jq -r .applicant state/agents/prov.json); PID=$(jq -r .participantId state/agents/prov.json)
PW=Simpl-demo-Applicant-1   # APPL_PW of agents-init.sh
# The participant's Tier 1 account at the governance authority: the applicant's login in the authority Keycloak realm 'onboarding' (OFFB-10, shim I14).
# The Off-boarding disables this account. It never touches the users of the participant's own agent (review 15 Dec 2026).
kc_admin() { command curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password http://localhost:52180/realms/master/protocol/openid-connect/token | jq -r .access_token; }   # authority Keycloak, debug port
UID_=$(curl -fsS -H "Authorization: Bearer $(kc_admin)" "http://localhost:52180/admin/realms/onboarding/users?username=$APPL&exact=true" | jq -r '.[0].id')
[ -n "$UID_" ] && [ "$UID_" != null ] || { echo "applicant $APPL not found in the onboarding realm"; exit 1; }
jq -n --arg e "$APPL" --arg p "$PW" --arg i "$UID_" --arg pid "$PID" '{email:$e,password:$p,userId:$i,participantId:$pid}' > state/agents/prov-user.json
./catalogue/set-ids.sh
echo "fresh provider participant $PID, Tier 1 account at the authority $APPL ($UID_), took $(( $(date +%s) - T0 )) s"
