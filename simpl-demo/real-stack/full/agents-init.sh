#!/bin/bash
# Phase 3: onboard one participant through the real authority onboarding and run the credential flow of plan 2.5 over the API, for one agent.
#   usage: ./agents-init.sh prov|cons     (idempotent: does nothing when the agent already has an active credential)
#          UI_CREDENTIAL=1 ./agents-init.sh cons   onboards a NEW participant (a new applicant cons.ui.<epoch>@example.com per run, so that the applicant request list has one row) and stops after step 3, state in state/agents/cons-ui.json:
#          the credential flow (steps 4 to 6) is then done through the UIs by smoke-helpers/phase3_ui.py. A revoked credential cannot be renewed through the UI in
#          v3.0.5 (IdP 403 "Active credential already present", onboarding-fe disables the upload once the request has a credentialId), so the UI run needs a fresh participant.
# Sources: ONBOARD.md (provider-iaa-chart v1.9.25 documents/user-manual/ONBOARD.md:12-23), the authority init job (authority-iaa-chart v1.9.25
# charts/templates/init-authority/job.yaml:128-400), openapi of authentication-provider-be v3.0.7 (tier1 v2) and identity-provider-be v3.0.5 (tier1 v2).
# All calls go to the debug ports on 127.0.0.1 (the backends do not check token signatures, phase A finding), tokens are real (Keycloak, realm onboarding and authority).
#   1. templates (e.j, T2IAA_M): one per participant type. Provider: type DATA_PROVIDER, attributes DATA_PROVIDER, DATA_PROVIDER_PUBLISHER, CATALOGUE_SEARCHER.
#      Consumer: the phase A template (CONSUMER, DATA_SEARCHER), the real onboarding allows one template per type (409 uc_onboarding_procedure_template_participant_type).
#   2. an applicant user per agent in realm onboarding creates the request, uploads ValidDoc.pdf, submits; the notary m.t approves; the participant exists in the IdP.
#   3. consumer only: m.m (IATTR_M) adds CATALOGUE_SEARCHER to the participant in SAP (IDENTITY-ATTR.md step 2), the attribute the authority Tier 2 ABAC wants for catalogue search.
#   4. participant AP: POST /keypairs, POST /keypairs/{id}/csr (commonName = Tier 2 FQDN, simpl.certificate.san).
#   5. applicant: PUT /participants/{id}/csr and POST /participants/{id}/credentials on the authority IdP (EJBCA pkcs10enroll).
#   6. participant AP: POST /credentials (retried while EJBCA OCSP answers UNKNOWN, D31), POST /identityAttributes/synchronize.
#   7. participant Users and Roles: assign the assignable attributes to roles (IDENTITY-ATTR.md step 5, PUT /roles/{id}/identityAttributes), so that the plugin login
#      of a user puts identity_attributes into the token (role attributes intersected with the participant attributes). prov: SD_PUBLISHER -> DATA_PROVIDER_PUBLISHER,
#      CATALOG_R -> CATALOGUE_SEARCHER. cons: CATALOG_R -> CATALOGUE_SEARCHER, RESEARCHER -> DATA_SEARCHER. Also done when the agent was initialised before.
set -euo pipefail
X=${1:?usage: agents-init.sh prov|cons}
HERE=$(cd "$(dirname "$0")" && pwd); cd "$HERE"
. phase-b/lib.sh
case $X in
  prov) AP=http://localhost:52205; UR=http://localhost:52204; ROLEMAP='SD_PUBLISHER:DATA_PROVIDER_PUBLISHER CATALOG_R:CATALOGUE_SEARCHER'; TYPE=DATA_PROVIDER; ORGNAME="Phase3 Data Provider"; T2H=tls.participant.prov.simpl.test
        TPLDESC="Data provider onboarding (phase 3)"; TPLATTRS='[{"code":"DATA_PROVIDER"},{"code":"DATA_PROVIDER_PUBLISHER"},{"code":"CATALOGUE_SEARCHER"}]'; EXTRA="" ;;
  cons) AP=http://localhost:52305; UR=http://localhost:52304; ROLEMAP='CATALOG_R:CATALOGUE_SEARCHER RESEARCHER:DATA_SEARCHER'; TYPE=CONSUMER; ORGNAME="Phase3 Consumer"; T2H=tls.participant.cons.simpl.test
        TPLDESC="Consumer onboarding (phase A)"; TPLATTRS=""; EXTRA='[{"code":"CONSUMER"},{"code":"DATA_SEARCHER"},{"code":"CATALOGUE_SEARCHER"}]' ;;
  *) echo "usage: agents-init.sh prov|cons" >&2; exit 2 ;;
esac
UI=${UI_CREDENTIAL:-0}; SUF=""; [ "$UI" = 1 ] && SUF=-ui
# Phase 5: FRESH=1 onboards a NEW participant with a new applicant (<x>.f.<epoch>@example.com) and installs its credential in the agent even when the agent already has one
# (the Off-boarding smoke destroys the provider's membership, offboarding/reonboard-provider.sh calls this). The agent AP changes participant id, run catalogue/set-ids.sh afterwards (D50).
FRESH=${FRESH:-0}
APPL=$X.applicant@example.com; [ "$UI" = 1 ] && APPL=$X.ui.$(date +%s)@example.com; [ "$FRESH" = 1 ] && APPL=$X.f.$(date +%s)@example.com; APPL_PW=Simpl-demo-Applicant-1
code() { echo "$1" | tail -n1; }
body() { echo "$1" | sed '$d'; }
log() { echo "[$X] $*"; }
mkdir -p state/agents; STATE=state/agents/$X$SUF.json
[ "$FRESH" = 1 ] && [ -f "$STATE" ] && cp "$STATE" "state/agents/$X-prev-$(date +%s).json"

for _ in $(seq 1 120); do curl -fsS -m 3 "$AP/actuator/health" 2>/dev/null | grep -q UP && break; sleep 3; done
roles_map() {
  local pair role attr rid
  for pair in $ROLEMAP; do
    role=${pair%%:*}; attr=${pair##*:}
    rid=$(for pg in 0 1 2 3 4; do curl -fsS "$UR/tier1/v2/roles?size=10&page=$pg"; echo; done | jq -rs --arg c "$role" '[.[].items[]?|select(.code==$c)][0].id // empty')
    [ -n "$rid" ] || { log "role $role not found in Users and Roles"; continue; }
    curl -fsS -o /dev/null -X PUT -H 'Content-Type: application/json' "$UR/tier1/v2/roles/$rid/identityAttributes" -d "[{\"code\":\"$attr\"}]" && log "role $role has identity attribute $attr"
  done
}
if [ "$UI" != 1 ] && [ "$FRESH" != 1 ] && [ "$(curl -s -o /dev/null -w '%{http_code}' $AP/tier1/v2/credentials/active)" = 200 ]; then roles_map; log "agent already has an active credential, nothing more to do"; exit 0; fi

# --- users and passwords (realm files hold only hashes)
AT=$(admin_token); H=(-H "Authorization: Bearer $AT")
setpw() { local id; id=$(curl -fsS "${H[@]}" "$KCADM/admin/realms/$1/users?username=$2&exact=true" | jq -r '.[0].id'); curl -fsS -o /dev/null -X PUT "${H[@]}" -H 'Content-Type: application/json' -d "{\"type\":\"password\",\"value\":\"$3\",\"temporary\":false}" "$KCADM/admin/realms/$1/users/$id/reset-password"; }
for u in m.t e.j m.m; do setpw authority $u "$DEMO_PASSWORD"; done
if [ "$(curl -fsS "${H[@]}" "$KCADM/admin/realms/onboarding/users?username=$APPL&exact=true" | jq length)" = 0 ]; then
  curl -fsS -o /dev/null -X POST "${H[@]}" -H 'Content-Type: application/json' -d "{\"username\":\"$APPL\",\"email\":\"$APPL\",\"firstName\":\"${X}\",\"lastName\":\"Applicant\",\"enabled\":true,\"emailVerified\":true}" "$KCADM/admin/realms/onboarding/users"
fi
setpw onboarding "$APPL" "$APPL_PW"
# The Keycloak plugin sometimes fails to reach Users and Roles (emulated amd64, first logins after a pause): the token then has no credential_id and the
# backends answer 401 "Missing required claims". Retry the login until the claim is there.
tok() { local t i; for i in 1 2 3 4 5 6; do t=$(token "$@"); echo "$t" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null | jq -e '.credential_id != null or .realm_access.roles[0] == null or (.iss|test("/onboarding"))' >/dev/null 2>&1 && { echo "$t"; return; }; sleep 3; done; echo "$t"; }
EJ=$(tok authority e.j "$DEMO_PASSWORD"); MT=$(tok authority m.t "$DEMO_PASSWORD"); MM=$(tok authority m.m "$DEMO_PASSWORD"); AT_APPL=$(tok onboarding "$APPL" "$APPL_PW")

# --- 1. template
PTID=$(curl -fsS "$ONB/v1/participantTypes" | jq -r --arg t "$TYPE" '.[]|select(.value==$t).id')
TPL=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates" | jq -r --arg d "$TPLDESC" '[.[]|select(.description==$d)][0].id // empty')
if [ -z "$TPL" ]; then
  MIME=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/mimeTypes" | jq -r '.content[]|select(.value=="application/pdf").id')
  TPL=$(curl -fsS -X POST -H "Authorization: Bearer $EJ" -H 'Content-Type: application/json' "$ONB/v1/onboardingProcedureTemplates" -d "{\"description\":\"$TPLDESC\",\"participantType\":{\"id\":\"$PTID\"},\"expirationTimeframe\":30,\"expirationTimeframeTimeUnit\":\"DAY\",\"applicationInstructions\":\"Upload the company registration extract (PDF).\",\"documentTemplates\":[{\"name\":\"Company extract\",\"description\":\"Company registration extract\",\"mandatory\":true,\"type\":\"UPLOAD\",\"mimeType\":{\"id\":\"$MIME\"}}]}" | jq -r .id)
  [ -n "$TPLATTRS" ] && curl -fsS -o /dev/null -X PUT -H "Authorization: Bearer $EJ" -H 'Content-Type: application/json' "$ONB/v1/onboardingProcedureTemplates/$TPL/identityAttributes" -d "$TPLATTRS"
  log "created template $TPL ($TPLDESC)"
else log "template $TPL ($TPLDESC)"; fi

# --- 2. onboarding
ORG="$ORGNAME $(date +%s)"
R=$(api POST "$ONB/tier1/v2/onboardingRequests" "$AT_APPL" "{\"applicant\":{\"firstName\":\"$X\",\"lastName\":\"Applicant\",\"email\":\"$APPL\"},\"onboardingProcedureTemplate\":{\"id\":\"$TPL\"},\"organization\":\"$ORG\"}")
[ "$(code "$R")" = 201 ] || { echo "create request failed: $R"; exit 1; }
REQ=$(body "$R" | jq -r .id); DOC=$(body "$R" | jq -r '.documents[0].id')
B64=$(base64 < test-data/ValidDoc.pdf | tr -d '\n')
api PATCH "$ONB/v1/onboardingRequests/$REQ/documents" "$AT_APPL" "{\"id\":\"$DOC\",\"filename\":\"ValidDoc.pdf\",\"content\":\"$B64\"}" >/dev/null
api POST "$ONB/v1/onboardingRequests/$REQ/submit" "$AT_APPL" >/dev/null
A=$(api POST "$ONB/v1/onboardingRequests/$REQ/approve" "$MT")
[ "$(code "$A")" = 200 ] || { echo "approve failed: $A"; exit 1; }
PID=$(body "$A" | jq -r .participantId); log "onboarded $ORG, participant id $PID"
echo "{\"participantId\":\"$PID\",\"organization\":\"$ORG\",\"applicant\":\"$APPL\",\"template\":\"$TPL\"}" > "$STATE"

# --- 3. participant level attributes (consumer)
if [ -n "$EXTRA" ]; then
  curl -fsS -o /dev/null -X PUT -H "Authorization: Bearer $MM" -H 'Content-Type: application/json' "$SAP/tier1/v2/participants/$PID/identityAttributes" -d "$EXTRA"
  log "SAP attributes of the participant: $(curl -fsS -H "Authorization: Bearer $MM" "$SAP/tier1/v2/participants/$PID/identityAttributes" | jq -r '[.[].code]|sort|join(",")')"
fi

if [ "$UI" = 1 ]; then log "UI mode: participant onboarded, credential flow is left to the UI"; exit 0; fi
# --- 4. key pair and CSR on the participant AP
KP=$(curl -fsS -X POST -H 'Content-Type: application/json' "$AP/tier1/v2/keypairs" -d "{\"name\":\"phase3-$X$([ "$FRESH" = 1 ] && echo -$(date +%s))\"}" | jq -r .id)
CSR=$(curl -fsS -X POST -H 'Content-Type: application/json' "$AP/tier1/v2/keypairs/$KP/csr" -d "{\"commonName\":\"$T2H\",\"country\":\"BE\",\"organization\":\"$ORG\",\"organizationalUnit\":\"Phase 3\"}")
log "key pair $KP, CSR made for $T2H"
# --- 5. authority IdP, as the applicant
C=$(curl -sS -o /dev/null -w '%{http_code}' -X PUT -H "Authorization: Bearer $AT_APPL" -H 'Content-Type: application/json' "$IDP/tier1/v2/participants/$PID/csr" -d "$CSR")
[ "$C" = 200 ] || [ "$C" = 204 ] || [ "$C" = 201 ] || { echo "CSR upload answered $C"; exit 1; }
CR=$(api POST "$IDP/tier1/v2/participants/$PID/credentials" "$AT_APPL" '{"reason":"phase 3 credential flow"}')
[ "$(code "$CR")" = 200 ] || [ "$(code "$CR")" = 201 ] || { echo "credential request failed: $CR"; exit 1; }
CONTENT=$(body "$CR" | jq -r .content); log "credential issued by the authority (EJBCA)"
# --- 6. install on the participant AP
for attempt in $(seq 1 20); do
  IR=$(curl -sS -w '\n%{http_code}' -X POST -H 'Content-Type: application/json' "$AP/tier1/v2/credentials" -d "$(jq -nc --arg c "$CONTENT" '{reason:"phase 3 credential flow",content:$c}')")
  c=$(code "$IR"); log "install credential, attempt $attempt: $c"
  [ "$c" = 200 ] || [ "$c" = 201 ] || [ "$c" = 204 ] && break
  [ "$c" = 400 ] || { echo "$IR"; exit 1; }
  sleep 15
done
curl -fsS -o /dev/null -X POST "$AP/tier1/v2/identityAttributes/synchronize" || log "identityAttributes/synchronize did not answer 2xx"
for _ in $(seq 1 24); do curl -fsS "$AP/tier1/v2/participant" >/dev/null 2>&1 && break; sleep 5; done
log "agent initialised: $(curl -fsS $AP/tier1/v2/participant | jq -c '{id,organization,isAuthority}')"
roles_map
