#!/bin/bash
# Phase A smoke test: waits for the stack, seeds it, then walks one full onboarding with curl only and reads the
# result back from the real Identity Provider and the real Security Attributes Provider.
# Prints ALL CHECKS PASSED or SOME CHECKS FAILED. Each run onboards a new organisation (name carries the epoch).
cd "$(dirname "$0")"
. ./lib.sh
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
./seed.sh >/dev/null || { echo "seed failed"; echo "SOME CHECKS FAILED"; exit 1; }

# 2. health and tokens
for s in "onboarding-be:$ONB" "identity-provider-be:$IDP" "security-attributes-provider-be:$SAP" "users-roles-be:$UR"; do
  check "${s%%:*} health UP" eval "curl -fsS -m 5 ${s#*:}/actuator/health | grep -q '\"UP\"'"
done
EJ=$(token authority "$MANAGER_USER" "$DEMO_PASSWORD"); MT=$(token authority "$NOTARY_USER" "$DEMO_PASSWORD"); AP=$(token onboarding "$APPLICANT_EMAIL" "$APPLICANT_PASSWORD")
check "token authority/$MANAGER_USER" nonempty "$EJ"
check "token authority/$NOTARY_USER" nonempty "$MT"
check "token onboarding/$APPLICANT_EMAIL" nonempty "$AP"
jwt() { echo "$1" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null; }
check "notary token carries role NOTARY in client-roles" eval "jwt '$MT' | jq -e '.\"client-roles\"|index(\"NOTARY\")' >/dev/null"
check "applicant token carries role APPLICANT in client-roles" eval "jwt '$AP' | jq -e '.\"client-roles\"|index(\"APPLICANT\")' >/dev/null"

# 3. reference data
check "SAP has the 9 built-in identity attributes" eq "$(curl -fsS "$SAP/tier1/v2/identityAttributes?size=100" | jq .total)" 9
check "Onboarding knows 4 participant types" eq "$(curl -fsS "$ONB/v1/participantTypes" | jq length)" 4
TPL=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates" | jq -r '[.[]|select(.description=="Consumer onboarding (phase A)")][0].id')
check "procedure template exists" nonempty "$TPL"
check "template carries CONSUMER and DATA_SEARCHER" eq \
  "$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates/$TPL" | jq -r '[.identityAttributes[].code]|sort|join(",")')" "CONSUMER,DATA_SEARCHER"

# 4. the onboarding
ORG="Smoke Co $(date +%s)"
R=$(api POST "$ONB/tier1/v2/onboardingRequests" "$AP" "{\"applicant\":{\"firstName\":\"Aliza\",\"lastName\":\"Clay\",\"email\":\"$APPLICANT_EMAIL\"},\"onboardingProcedureTemplate\":{\"id\":\"$TPL\"},\"organization\":\"$ORG\"}")
check "applicant creates request (201)" eq "$(code "$R")" 201
REQ=$(body "$R" | jq -r .id); DOC=$(body "$R" | jq -r '.documents[0].id')
check "request is IN_PROGRESS" eq "$(body "$R" | jq -r .status.value)" IN_PROGRESS
check "request has no participant id yet" eq "$(body "$R" | jq -r '.participantId // "none"')" none
check "submit without document is refused (400)" eq "$(code "$(api POST "$ONB/v1/onboardingRequests/$REQ/submit" "$AP")")" 400
B64=$(printf '%%PDF-1.4 demo extract' | base64)
UP_BODY="{\"id\":\"$DOC\",\"filename\":\"ValidDoc.pdf\",\"content\":\"$B64\"}"
U=$(api PATCH "$ONB/v1/onboardingRequests/$REQ/documents" "$AP" "$UP_BODY")
check "upload ValidDoc.pdf (200)" eq "$(code "$U")" 200
S=$(api POST "$ONB/v1/onboardingRequests/$REQ/submit" "$AP")
check "submit (200) gives IN_REVIEW" eq "$(code "$S") $(body "$S" | jq -r .status.value)" "200 IN_REVIEW"
check "applicant cannot approve in IN_REVIEW (403 Operation not permitted)" eq "$(code "$(api POST "$ONB/v1/onboardingRequests/$REQ/approve" "$AP")")" 403
check "notary sees the request in the list" eq "$(curl -fsS -H "Authorization: Bearer $MT" "$ONB/v1/onboardingRequests?size=100" | jq --arg r "$REQ" '[.content[]|select(.id==$r)]|length')" 1
A=$(api POST "$ONB/v1/onboardingRequests/$REQ/approve" "$MT")
check "notary approves (200) and status is APPROVED" eq "$(code "$A") $(body "$A" | jq -r .status.value)" "200 APPROVED"
PID=$(body "$A" | jq -r .participantId)
check "approved request carries a participant id" nonempty "$PID"
check "second approve is refused (400)" eq "$(code "$(api POST "$ONB/v1/onboardingRequests/$REQ/approve" "$MT")")" 400

# 5. read back from the real Identity Provider and Security Attributes Provider
P=$(curl -fsS "$IDP/tier1/v2/participants/$PID")
check "Identity Provider returns the participant by id" eq "$(echo "$P" | jq -r .id)" "$PID"
check "Identity Provider has the organisation" eq "$(echo "$P" | jq -r .organization)" "$ORG"
check "Identity Provider has the applicant e-mail" eq "$(echo "$P" | jq -r .applicantEmail)" "$APPLICANT_EMAIL"
check "participant is not an authority" eq "$(echo "$P" | jq -r .isAuthority)" false
check "participant is in the Identity Provider list" eq "$(curl -fsS "$IDP/tier1/v2/participants?size=200" | jq --arg p "$PID" '[.items[]|select(.id==$p)]|length')" 1
IA=$(curl -fsS "$SAP/tier1/v2/participants/$PID/identityAttributes")
check "SAP returns exactly CONSUMER and DATA_SEARCHER" eq "$(echo "$IA" | jq -r '[.[].code]|sort|join(",")')" "CONSUMER,DATA_SEARCHER"
check "SAP attributes are enabled" eq "$(echo "$IA" | jq '[.[]|select(.enabled)]|length')" 2

echo
echo "organisation: $ORG"
echo "participant id: $PID"
echo "identity attributes: $(echo "$IA" | jq -r '[.[].code]|join(", ")')"
echo "passed $PASS, failed $FAIL"
if [ "$FAIL" = 0 ]; then echo "ALL CHECKS PASSED"; else echo "SOME CHECKS FAILED"; exit 1; fi
