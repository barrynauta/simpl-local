#!/usr/bin/env bash
# Smoke test of the running stack (curl only). Exits non-zero on the first failure.
# applicant1 creates a request, adds a document and submits; notary1 lists it, approves it and deletes it;
# other1 gets 403 on the request list; no token gets 401.
set -euo pipefail

API=${API_URL:-http://localhost:8396}
TOKEN_URL=${TOKEN_URL:-http://localhost:8393/realms/simpl/protocol/openid-connect/token}
CLIENT=${TOKEN_CLIENT:-onboarding-tests}
RUN=$(date +%s)-$RANDOM
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT

fail() { echo "FAIL: $*" >&2; exit 1; }
ok() { echo "ok   $*"; }

token() {
  curl -sf -d grant_type=password -d "client_id=$CLIENT" -d "username=$1" -d "password=$1-pw" "$TOKEN_URL" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
}

# call METHOD PATH TOKEN [BODY]: prints the status code, body in $TMP/body
call() {
  local method=$1 path=$2 tok=$3 body=${4:-}
  local args=(-s -o "$TMP/body" -w '%{http_code}' -X "$method" -H 'Accept: application/json')
  [ -n "$tok" ] && args+=(-H "Authorization: Bearer $tok")
  [ -n "$body" ] && args+=(-H 'Content-Type: application/json' --data-binary "$body")
  curl "${args[@]}" "$API$path"
}

json() { python3 -c "import json,sys; d=json.load(open('$TMP/body')); print($1)"; }

expect() {
  local want=$1 got=$2 what=$3
  [ "$got" = "$want" ] || { echo "body: $(head -c 600 "$TMP/body")" >&2; fail "$what: expected $want, got $got"; }
  ok "$what ($got)"
}

MANAGER=$(token manager1)
APPLICANT=$(token applicant1)
NOTARY=$(token notary1)
OTHER=$(token other1)
ok "tokens for manager1, applicant1, notary1, other1"

# A CONSUMER template must exist; create one when it is missing (first run on a clean store).
code=$(call GET /v1/onboardingProcedureTemplates "$MANAGER")
expect 200 "$code" "manager1 lists templates"
has=$(json "any(t['participantType']['value']=='CONSUMER' for t in d)")
if [ "$has" != "True" ]; then
  code=$(call POST /v1/onboardingProcedureTemplates "$MANAGER" '{"participantType":{"id":"8c6b2d1a-5f3e-4a77-8d2c-000000000001"},"description":"Consumer onboarding","documentTemplates":[{"name":"Statutes","description":"Company statutes","mandatory":true,"mimeType":{"id":"6f1c0a2e-0d5b-4c1e-9a51-000000000001"},"type":"UPLOAD"}],"identityAttributes":[{"code":"CONSUMER"}],"expirationTimeframe":30,"expirationTimeframeTimeUnit":"DAY"}')
  expect 201 "$code" "manager1 creates the CONSUMER template"
fi

code=$(call POST /tier1/v2/onboardingRequests "$APPLICANT" "{\"organization\":\"Smoke $RUN\",\"contactEmail\":\"smoke@example.org\",\"participantType\":{\"value\":\"CONSUMER\"}}")
expect 201 "$code" "applicant1 creates a request"
RID=$(json "d['id']")

# Fill every document slot with a small PDF.
PDF_B64=$(printf '%%PDF-1.4\n%% smoke\n1 0 obj<<>>endobj\ntrailer<<>>\n%%%%EOF\n' | base64 | tr -d '\n')
for DID in $(json "' '.join(x['id'] for x in d['documents'])"); do
  code=$(call PATCH "/v1/onboardingRequests/$RID/documents" "$APPLICANT" "{\"id\":\"$DID\",\"filename\":\"statutes.pdf\",\"content\":\"$PDF_B64\"}")
  expect 200 "$code" "applicant1 uploads document $DID"
done

code=$(call POST "/v1/onboardingRequests/$RID/submit" "$APPLICANT")
expect 200 "$code" "applicant1 submits"

# Wait for the evaluation to end (IN_REVIEW, or APPROVED by an automatic approval rule).
status=""
for _ in $(seq 1 30); do
  code=$(call GET "/v1/onboardingRequests/$RID" "$NOTARY")
  status=$(json "d['status']['value']")
  [ "$status" = "EVALUATING" ] || break
  sleep 1
done
ok "request status after submit: $status"

code=$(call GET "/v1/onboardingRequests?size=100&sort=creationTimestamp,DESC&organization=Smoke%20$RUN" "$NOTARY")
expect 200 "$code" "notary1 lists requests"
found=$(json "any(r['id']=='$RID' for r in d['content'])")
[ "$found" = "True" ] || fail "notary1 does not see request $RID"
ok "notary1 sees the request"

if [ "$status" = "IN_REVIEW" ]; then
  code=$(call POST "/v1/onboardingRequests/$RID/approve" "$NOTARY")
  expect 200 "$code" "notary1 approves"
  [ "$(json "d['status']['value']")" = "APPROVED" ] || fail "request not APPROVED"
  [ -n "$(json "d.get('participantId','')")" ] || fail "participantId not set"
  ok "request APPROVED with participantId"
  # Clean up so repeated runs stay under the limit of requests per applicant (D15).
  code=$(call DELETE "/v1/onboardingRequests/$RID" "$NOTARY")
  expect 204 "$code" "notary1 deletes the approved request"
elif [ "$status" != "APPROVED" ]; then
  code=$(call POST "/v1/onboardingRequests/$RID/reject" "$NOTARY" '{"rejectionCause":"Smoke test"}')
  expect 409 "$code" "reject outside IN_REVIEW is refused"
fi

code=$(call GET /v1/onboardingRequests "$OTHER")
expect 403 "$code" "other1 lists requests"
code=$(call GET /v1/onboardingRequests "")
expect 401 "$code" "no token lists requests"
[ "$(json "d['type']")" = "urn:problem-type:simpl:onboarding:authenticationRequired" ] || fail "401 problem type"
ok "401 body is a D4 problem"

echo "SMOKE PASSED (request $RID)"
