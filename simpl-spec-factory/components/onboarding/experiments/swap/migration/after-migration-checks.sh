#!/bin/bash
# Uses the migrated data through the real Tier 1 gateway, as the users would: the applicant sees their own requests, a migrated
# IN_PROGRESS request is completed, submitted and approved, the participant appears in the real Identity Provider.
# Needs the build running on auth_onboarding_mig (swap.sh on with SWAP_DB=auth_onboarding_mig) and the upstream snapshot.
set -uo pipefail
HERE=$(cd "$(dirname "$0")" && pwd)
. "$HERE/tokens.sh"
code() { echo "$1" | tail -n1; }
body() { echo "$1" | sed '$d'; }
SNAP=$HERE/../results/migration-upstream-before.json
PASS=0; FAIL=0
ck() { if [ "$2" = "$3" ]; then PASS=$((PASS+1)); echo "ok   $1 ($2)"; else FAIL=$((FAIL+1)); echo "FAIL $1 (expected $3, got $2)"; fi; }
A_UP=$(jq --arg e "$APPLICANT_EMAIL" '[.requests[]|select(.applicant.email==$e)]|length' "$SNAP")
A_BU=$(for pg in 0 1 2 3; do curl -fsS -H "Authorization: Bearer $AP" "$GW/onboardingApplicantApi/v1/onboardingRequests?size=100&page=$pg"; echo; done | jq -s '[.[].content[]?]|length')
ck "applicant $APPLICANT_EMAIL sees as many requests in the build as upstream had" "$A_BU" "$A_UP"
# the revision request: IN_PROGRESS after a revision, one uploaded document and one the notary asked for (no content yet)
OPEN=$(jq -r '[.requests[]|select(.organization|test("^Migration Co .* revision$"))][0].id' "$SNAP")
R=$(curl -fsS -H "Authorization: Bearer $AP" "$GW/onboardingApplicantApi/v1/onboardingRequests/$OPEN")
ck "the applicant opens the migrated IN_PROGRESS request" "$(echo "$R" | jq -r .status.value)" IN_PROGRESS
DOC=$(echo "$R" | jq -r '[.documents[]|select(.hasContent|not)][0].id'); B64=$(base64 < "$FULL/test-data/ValidDoc.pdf" | tr -d '\n')
U=$(api PATCH "$GW/onboardingApplicantApi/v1/onboardingRequests/$OPEN/documents" "$AP" "{\"id\":\"$DOC\",\"filename\":\"ValidDoc.pdf\",\"content\":\"$B64\"}")
ck "upload into the document the notary asked for (migrated, no content yet)" "$(code "$U")" 200; [ "$(code "$U")" = 200 ] || body "$U" | head -c 400
S=$(api POST "$GW/onboardingApplicantApi/v1/onboardingRequests/$OPEN/submit" "$AP")
ck "submit gives IN_REVIEW" "$(code "$S") $(body "$S" | jq -r .status.value 2>/dev/null)" "200 IN_REVIEW"; [ "$(code "$S")" = 200 ] || body "$S" | head -c 400
A=$(api POST "$GW/onboardingManagementApi/v1/onboardingRequests/$OPEN/approve" "$MT")
ck "notary approves through the gateway" "$(code "$A") $(body "$A" | jq -r .status.value)" "200 APPROVED"
PID=$(body "$A" | jq -r .participantId)
ck "the real Identity Provider has the participant" "$(curl -fsS http://localhost:52102/tier1/v2/participants/$PID | jq -r .organization)" "$(echo "$R" | jq -r .organization)"
ck "the real SAP has its attributes" "$(curl -fsS http://localhost:52103/tier1/v2/participants/$PID/identityAttributes | jq -r '[.[].code]|sort|join(",")')" "CONSUMER,DATA_SEARCHER"
REV=$(jq -r '[.requests[]|select(.organization|test("^Migration Co .* revision$"))][0].id' "$SNAP")
ck "the applicant sees both comments of the migrated revision request (before approval)" "$(curl -fsS -H "Authorization: Bearer $AP" "$GW/onboardingApplicantApi/v1/onboardingRequests/$REV" | jq '.comments|length')" 2
APPR=$(jq -r '[.requests[]|select(.status.value=="APPROVED")][0].id' "$SNAP")
ck "a migrated APPROVED request cannot be approved again" "$(code "$(api POST "$GW/onboardingManagementApi/v1/onboardingRequests/$APPR/approve" "$MT")")" 400
echo "passed $PASS, failed $FAIL"
