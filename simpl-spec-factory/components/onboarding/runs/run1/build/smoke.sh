#!/usr/bin/env bash
# Smoke test of the main flow (build profile finish line): token for applicant1, create a template if none,
# create an onboarding request, add a document, submit; notary1 lists it and approves it;
# other1 gets 403 on the request list; no token gets 401. Needs curl and jq.
set -euo pipefail
API=${API_URL:-http://localhost:8396}
TOKEN_URL=${TOKEN_URL:-http://localhost:8393/realms/simpl/protocol/openid-connect/token}
CLIENT=${TOKEN_CLIENT:-onboarding-tests}
RUN=$(date +%s)-$RANDOM
fail() { echo "FAIL: $*" >&2; exit 1; }
token() {
  curl -fsS -X POST "$TOKEN_URL" --data-urlencode "grant_type=password" --data-urlencode "client_id=$CLIENT" \
    --data-urlencode "username=$1" --data-urlencode "password=$1-pw" --data-urlencode "scope=openid" | jq -r .access_token
}
# call METHOD PATH TOKEN [BODY] -> prints body, sets CODE
call() {
  local out; out=$(mktemp)
  local args=(-sS -o "$out" -w '%{http_code}' -X "$1" "$API$2" -H 'Accept: application/json')
  [ -n "${3:-}" ] && args+=(-H "Authorization: Bearer $3")
  [ -n "${4:-}" ] && args+=(-H 'Content-Type: application/json' --data-binary "$4")
  CODE=$(curl "${args[@]}"); BODY=$(cat "$out"); rm -f "$out"
}
expect() { [ "$CODE" = "$1" ] || fail "$2: expected $1, got $CODE: $BODY"; echo "ok   $2 ($CODE)"; }

APPLICANT=$(token applicant1); NOTARY=$(token notary1); MANAGER=$(token manager1); OTHER=$(token other1)

# a template for CONSUMER with one mandatory upload document (create once; 409 if it already exists)
call GET "/v1/mimeTypes?page=0&size=100" "$MANAGER"; expect 200 "manager lists mime types"
PDF=$(echo "$BODY" | jq -r '.content[] | select(.value=="application/pdf") | .id' | head -1)
[ -n "$PDF" ] || fail "no application/pdf mime type"
call GET /v1/onboardingProcedureTemplates "$MANAGER"; expect 200 "manager lists templates"
TPL=$(echo "$BODY" | jq -r '.[] | select(.participantType.value=="CONSUMER") | .id' | head -1)
if [ -z "$TPL" ]; then
  call GET /v1/participantTypes "$MANAGER"; expect 200 "manager lists participant types"
  PT=$(echo "$BODY" | jq -r '.[] | select(.value=="CONSUMER") | .id')
  call POST /v1/onboardingProcedureTemplates "$MANAGER" "{\"participantType\":{\"id\":\"$PT\"},\"description\":\"Consumer onboarding\",\"expirationTimeframe\":30,\"expirationTimeframeTimeUnit\":\"DAY\",\"applicationInstructions\":\"Upload the statutes.\",\"identityAttributes\":[{\"code\":\"CONSUMER\"}],\"documentTemplates\":[{\"name\":\"Statutes\",\"description\":\"Company statutes\",\"mandatory\":true,\"type\":\"UPLOAD\",\"mimeType\":{\"id\":\"$PDF\"}}]}"
  expect 201 "manager creates CONSUMER template"
  TPL=$(echo "$BODY" | jq -r .id)
fi

call POST /tier1/v2/onboardingRequests "$APPLICANT" "{\"organization\":\"Smoke Org $RUN\",\"contactEmail\":\"smoke-$RUN@example.org\",\"participantType\":{\"value\":\"CONSUMER\"}}"
expect 201 "applicant creates onboarding request"
REQ=$(echo "$BODY" | jq -r .id)
[ "$(echo "$BODY" | jq -r .status.value)" = IN_PROGRESS ] || fail "status is not IN_PROGRESS"

DOC=$(echo "$BODY" | jq -r '.documents[0].id')
PDFB64=$(printf '%%PDF-1.4\n%% smoke\n' | base64 | tr -d '\n')
call PATCH "/v1/onboardingRequests/$REQ/documents" "$APPLICANT" "{\"id\":\"$DOC\",\"filename\":\"statutes.pdf\",\"content\":\"$PDFB64\"}"
expect 200 "applicant uploads document"

call POST "/v1/onboardingRequests/$REQ/submit" "$APPLICANT"; expect 200 "applicant submits"
echo "     status after submit: $(echo "$BODY" | jq -r .status.value)"
for _ in $(seq 1 20); do
  call GET "/v1/onboardingRequests/$REQ" "$APPLICANT"
  [ "$(echo "$BODY" | jq -r .status.value)" = IN_REVIEW ] && break; sleep 1
done
[ "$(echo "$BODY" | jq -r .status.value)" = IN_REVIEW ] || fail "request did not reach IN_REVIEW"

call GET "/v1/onboardingRequests?organization=Smoke%20Org%20$RUN&page=0&size=10" "$NOTARY"; expect 200 "notary lists requests"
[ "$(echo "$BODY" | jq -r '.content[0].id')" = "$REQ" ] || fail "notary list does not hold the request"

call POST "/v1/onboardingRequests/$REQ/approve" "$NOTARY"; expect 200 "notary approves"
[ "$(echo "$BODY" | jq -r .status.value)" = APPROVED ] || fail "status is not APPROVED"
[ "$(echo "$BODY" | jq -r .participantId)" != null ] || fail "participantId not set"

call GET "/v1/onboardingRequests?page=0&size=10" "$OTHER"; expect 403 "other1 lists requests"
[ "$(echo "$BODY" | jq -r .type)" = "urn:problem-type:simpl:onboarding:accessDenied" ] || fail "403 type"
call GET "/v1/onboardingRequests?page=0&size=10" ""; expect 401 "no token lists requests"
[ "$(echo "$BODY" | jq -r .type)" = "urn:problem-type:simpl:onboarding:authenticationRequired" ] || fail "401 type"
echo "SMOKE PASSED"
