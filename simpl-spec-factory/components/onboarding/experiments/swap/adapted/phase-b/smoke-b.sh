#!/bin/bash
# Phase A and B smoke test of ../../iaa/smoke.sh on the new names (phase 1 check 7). Original header: Smoke test: waits for the stack, seeds it, then walks full onboardings with curl only and reads the result back from the real
# Identity Provider and Security Attributes Provider. Flow 1 goes straight to the backends (phase A), flow 2 through the Tier 1
# gateway (phase B: signature check, RBAC, route prefixes). A forged NOTARY token is refused by the gateway and accepted by a backend.
# SWAP COPY (experiments/swap/adapted): create body carries contactEmail (build D14: required).
# Prints ALL CHECKS PASSED or SOME CHECKS FAILED. Each run onboards a new organisation (name carries the epoch).
HERE=$(cd "$(dirname "$0")" && pwd)
cd "$HERE"
. "$HERE/lib.sh"
PASS=0; FAIL=0
check() { # description, then a condition as a command
  local d=$1; shift
  if "$@" >/dev/null 2>&1; then PASS=$((PASS+1)); echo "ok   $d"; else FAIL=$((FAIL+1)); echo "FAIL $d"; fi
}
eq() { [ "$1" = "$2" ]; }
nonempty() { [ -n "$1" ] && [ "$1" != null ]; }
code() { echo "$1" | tail -n1; }
body() { echo "$1" | sed '$d'; }

# 1. wait and seed (seed.sh waits for the four backends itself)
for _ in $(seq 1 120); do
  curl -fsS -m 3 "$KC/realms/authority/.well-known/openid-configuration" >/dev/null 2>&1 &&
  curl -fsS -m 3 "$KC/realms/onboarding/.well-known/openid-configuration" >/dev/null 2>&1 && break
  sleep 3
done
"$HERE/seed.sh" >/dev/null || { echo "seed failed"; echo "SOME CHECKS FAILED"; exit 1; }

# 2. health and tokens
for s in "tier1-gateway:$GW" "onboarding-be:$ONB" "identity-provider-be:$IDP" "security-attributes-provider-be:$SAP" "users-roles-be:$UR"; do
  check "${s%%:*} health UP" eval "curl -fsS -m 5 ${s#*:}/actuator/health | grep -q '\"UP\"'"
done
EJ=$(token authority "$MANAGER_USER" "$DEMO_PASSWORD"); MT=$(token authority "$NOTARY_USER" "$DEMO_PASSWORD"); AP=$(token onboarding "$APPLICANT_EMAIL" "$APPLICANT_PASSWORD")
check "token authority/$MANAGER_USER" nonempty "$EJ"
check "token authority/$NOTARY_USER" nonempty "$MT"
check "token onboarding/$APPLICANT_EMAIL" nonempty "$AP"
jwt() { echo "$1" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null; }
check "notary token carries role NOTARY in client-roles" eval "jwt '$MT' | jq -e '.\"client-roles\"|index(\"NOTARY\")' >/dev/null"
check "applicant token carries role APPLICANT in client-roles" eval "jwt '$AP' | jq -e '.\"client-roles\"|index(\"APPLICANT\")' >/dev/null"
check "token issuer is the public URL ($GW/auth/realms/authority)" eq "$(jwt "$MT" | jq -r .iss)" "$GW/auth/realms/authority"

# 3. reference data
check "SAP has the 9 built-in identity attributes" eq "$(curl -fsS "$SAP/tier1/v2/identityAttributes?size=100" | jq .total)" 9
check "Onboarding knows 4 participant types" eq "$(curl -fsS "$ONB/v1/participantTypes" | jq length)" 4
TPL=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates" | jq -r '[.[]|select(.description=="Consumer onboarding (phase A)")][0].id')
check "procedure template exists" nonempty "$TPL"
check "template carries CONSUMER and DATA_SEARCHER" eq \
  "$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates/$TPL" | jq -r '[.identityAttributes[].code]|sort|join(",")')" "CONSUMER,DATA_SEARCHER"

# 4. one onboarding. flow <label> <applicant base> <management base> <identity provider base> <SAP base> <expected approve code for the applicant>
flow() {
  local L=$1 AB=$2 MB=$3 IB=$4 SB=$5 ORG R REQ DOC UP_BODY U S A PID P IA B64
  ORG="Smoke Co $L $(date +%s)"
  R=$(api POST "$AB/tier1/v2/onboardingRequests" "$AP" "{\"applicant\":{\"firstName\":\"Aliza\",\"lastName\":\"Clay\",\"email\":\"$APPLICANT_EMAIL\"},\"onboardingProcedureTemplate\":{\"id\":\"$TPL\"},\"organization\":\"$ORG\",\"contactEmail\":\"$APPLICANT_EMAIL\"}")
  check "[$L] applicant creates request (201)" eq "$(code "$R")" 201
  REQ=$(body "$R" | jq -r .id); DOC=$(body "$R" | jq -r '.documents[0].id')
  check "[$L] request is IN_PROGRESS" eq "$(body "$R" | jq -r .status.value)" IN_PROGRESS
  check "[$L] request has no participant id yet" eq "$(body "$R" | jq -r '.participantId // "none"')" none
  check "[$L] submit without document is refused (400)" eq "$(code "$(api POST "$AB/v1/onboardingRequests/$REQ/submit" "$AP")")" 400
  B64=$(printf '%%PDF-1.4 demo extract' | base64)
  UP_BODY="{\"id\":\"$DOC\",\"filename\":\"ValidDoc.pdf\",\"content\":\"$B64\"}"
  U=$(api PATCH "$AB/v1/onboardingRequests/$REQ/documents" "$AP" "$UP_BODY")
  check "[$L] upload ValidDoc.pdf (200)" eq "$(code "$U")" 200
  S=$(api POST "$AB/v1/onboardingRequests/$REQ/submit" "$AP")
  check "[$L] submit (200) gives IN_REVIEW" eq "$(code "$S") $(body "$S" | jq -r .status.value)" "200 IN_REVIEW"
  check "[$L] applicant cannot approve (403)" eq "$(code "$(api POST "$AB/v1/onboardingRequests/$REQ/approve" "$AP")")" 403
  # read every page: the list grows with each smoke run and the server caps the page size (same bug as the IdP list, fixed in phase 2)
  RL=$(for pg in $(seq 0 99); do P=$(curl -fsS -H "Authorization: Bearer $MT" "$MB/v1/onboardingRequests?size=100&page=$pg"); echo "$P"; [ "$(echo "$P" | jq '.content|length')" = 0 ] && break; done | jq -s '[.[].content[]]')
  check "[$L] notary sees the request in the list" eq "$(echo "$RL" | jq --arg r "$REQ" '[.[]|select(.id==$r)]|length')" 1
  A=$(api POST "$MB/v1/onboardingRequests/$REQ/approve" "$MT")
  check "[$L] notary approves (200) and status is APPROVED" eq "$(code "$A") $(body "$A" | jq -r .status.value)" "200 APPROVED"
  PID=$(body "$A" | jq -r .participantId)
  check "[$L] approved request carries a participant id" nonempty "$PID"
  check "[$L] second approve is refused (400)" eq "$(code "$(api POST "$MB/v1/onboardingRequests/$REQ/approve" "$MT")")" 400
  P=$(curl -fsS -H "Authorization: Bearer $MT" "$IB/tier1/v2/participants/$PID")
  check "[$L] Identity Provider returns the participant by id" eq "$(echo "$P" | jq -r .id)" "$PID"
  check "[$L] Identity Provider has the organisation" eq "$(echo "$P" | jq -r .organization)" "$ORG"
  check "[$L] Identity Provider has the applicant e-mail" eq "$(echo "$P" | jq -r .applicantEmail)" "$APPLICANT_EMAIL"
  check "[$L] participant is not an authority" eq "$(echo "$P" | jq -r .isAuthority)" false
  check "[$L] participant is in the Identity Provider list" eq "$(for pg in $(seq 0 49); do curl -fsS -H "Authorization: Bearer $MT" "$IB/tier1/v2/participants?size=10&page=$pg"; echo; done | jq -s --arg p "$PID" '[.[].items[]|select(.id==$p)]|length')" 1   # the IdP caps size at 10: read all pages (phase 2)
  IA=$(curl -fsS -H "Authorization: Bearer $MT" "$SB/tier1/v2/participants/$PID/identityAttributes")
  check "[$L] SAP returns exactly CONSUMER and DATA_SEARCHER" eq "$(echo "$IA" | jq -r '[.[].code]|sort|join(",")')" "CONSUMER,DATA_SEARCHER"
  check "[$L] SAP attributes are enabled" eq "$(echo "$IA" | jq '[.[]|select(.enabled)]|length')" 2
  echo "[$L] organisation: $ORG, participant id: $PID, identity attributes: $(echo "$IA" | jq -r '[.[].code]|join(", ")')"
  LAST_PID=$PID
}
flow direct "$ONB" "$ONB" "$IDP" "$SAP"
flow gateway "$GW/onboardingApplicantApi" "$GW/onboardingManagementApi" "$GW/identityManagementApi" "$GW/sapApi"

# 5. gateway: authentication, signature, RBAC
echo
check "gateway: no token gives 401" eq "$(curl -s -o /dev/null -w '%{http_code}' "$GW/onboardingManagementApi/v1/onboardingRequests")" 401
check "gateway: an applicant-realm token is not accepted outside the /onboardingApplicantApi routes (401 on SAP)" eq "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $AP" "$GW/sapApi/tier1/v2/identityAttributes")" 401
check "gateway: notary token can list SAP identity attributes (200)" eq "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $MT" "$GW/sapApi/tier1/v2/identityAttributes")" 200
# forged token: the applicant's token with client-roles edited to NOTARY, original signature kept
H=$(echo "$AP" | cut -d. -f1); PL=$(echo "$AP" | cut -d. -f2); SG=$(echo "$AP" | cut -d. -f3)
NP=$(jwt "$AP" | jq -c '."client-roles"=["NOTARY"]' | base64 | tr -d '=\n' | tr '/+' '_-')
FORGED="$H.$NP.$SG"
check "gateway: forged NOTARY token is refused (401)" eq "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $FORGED" "$GW/onboardingManagementApi/v1/onboardingRequests")" 401
# a fresh request in IN_REVIEW to try the forged approve on, through the gateway and straight at the backend
ORG="Smoke Co forged $(date +%s)"
R=$(api POST "$GW/onboardingApplicantApi/tier1/v2/onboardingRequests" "$AP" "{\"applicant\":{\"firstName\":\"Aliza\",\"lastName\":\"Clay\",\"email\":\"$APPLICANT_EMAIL\"},\"onboardingProcedureTemplate\":{\"id\":\"$TPL\"},\"organization\":\"$ORG\",\"contactEmail\":\"$APPLICANT_EMAIL\"}")
REQ=$(body "$R" | jq -r .id); DOC=$(body "$R" | jq -r '.documents[0].id'); B64=$(printf '%%PDF-1.4 demo extract' | base64)
api PATCH "$GW/onboardingApplicantApi/v1/onboardingRequests/$REQ/documents" "$AP" "{\"id\":\"$DOC\",\"filename\":\"ValidDoc.pdf\",\"content\":\"$B64\"}" >/dev/null
api POST "$GW/onboardingApplicantApi/v1/onboardingRequests/$REQ/submit" "$AP" >/dev/null
check "gateway: forged NOTARY approve is refused (401) and the request stays IN_REVIEW" eq \
  "$(code "$(api POST "$GW/onboardingManagementApi/v1/onboardingRequests/$REQ/approve" "$FORGED")") $(curl -fsS -H "Authorization: Bearer $MT" "$GW/onboardingManagementApi/v1/onboardingRequests/$REQ" | jq -r .status.value)" "401 IN_REVIEW"
FA=$(api POST "$ONB/v1/onboardingRequests/$REQ/approve" "$FORGED")
echo "FINDING: the same forged token sent straight to onboarding-be (no gateway) answered HTTP $(code "$FA"); the backend does not verify signatures"
check "finding: onboarding-be accepts the forged NOTARY token without the gateway (200 APPROVED)" eq "$(code "$FA") $(body "$FA" | jq -r .status.value)" "200 APPROVED"

echo
echo "passed $PASS, failed $FAIL"
if [ "$FAIL" = 0 ]; then echo "ALL CHECKS PASSED"; else echo "SOME CHECKS FAILED"; exit 1; fi
