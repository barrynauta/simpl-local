#!/usr/bin/env bash
# Smoke test of the finish line, through the Tier 1 gateway only (http://localhost:8396).
# Needs curl, jq and openssl. Safe to run more than once: every run uses its own organisation name.
set -euo pipefail

G=${GATEWAY_URL:-http://localhost:8396}
APP=$G/onboardingApplicantApi
MGT=$G/onboardingManagementApi
IDP=$G/identityApplicantApi
STUBS=${STUBS_URL:-http://localhost:8390}
RUN=$(date +%s)-$RANDOM
PASS=0
FAIL=0

ok() { echo "  ok   $1"; PASS=$((PASS + 1)); }
ko() { echo "  FAIL $1"; FAIL=$((FAIL + 1)); }
check() { if [ "$2" = "$3" ]; then ok "$1 ($2)"; else ko "$1: expected $3, got $2"; fi; }

token() { # realm user
  curl -sf -d grant_type=password -d client_id=onboarding-tests -d username="$2" -d password="$2-Pass1!" \
    "$G/auth/realms/$1/protocol/openid-connect/token" | jq -r .access_token
}

# call METHOD URL TOKEN [BODY]: prints the body to $OUT and the status code to stdout
OUT=$(mktemp)
trap 'rm -f "$OUT" "$OUT.pem1" "$OUT.pem2"' EXIT
call() {
  local args=(-s -o "$OUT" -w '%{http_code}' -X "$1" "$2")
  [ -n "$3" ] && args+=(-H "Authorization: Bearer $3")
  [ $# -ge 4 ] && args+=(-H 'Content-Type: application/json' --data-binary "$4")
  curl "${args[@]}"
}

echo "Smoke run $RUN against $G"
APPLICANT=$(token onboarding applicant1)
NOTARY=$(token authority notary1)
MANAGER=$(token authority manager1)
OTHER=$(token authority other1)
[ -n "$APPLICANT" ] && [ -n "$NOTARY" ] && [ -n "$MANAGER" ] && [ -n "$OTHER" ] && ok "tokens for applicant1, notary1, manager1, other1"

echo "Set-up by manager1: MIME type and a template for DATA_PROVIDER"
call GET "$MGT/v1/mimeTypes?size=100" "$MANAGER" >/dev/null
PDF_ID=$(jq -r '.content[] | select(.value=="application/pdf") | .id' "$OUT" | head -1)
if [ -z "$PDF_ID" ]; then
  code=$(call POST "$MGT/v1/mimeTypes" "$MANAGER" '{"value":"application/pdf","description":"PDF document"}')
  check "create MIME type application/pdf" "$code" 201
  PDF_ID=$(jq -r .id "$OUT")
fi
call GET "$MGT/v1/participantTypes" "" >/dev/null
PT_ID=$(jq -r '.[] | select(.value=="DATA_PROVIDER") | .id' "$OUT")
call GET "$MGT/v1/onboardingProcedureTemplates" "$MANAGER" >/dev/null
TPL_ID=$(jq -r --arg pt "$PT_ID" '.[] | select(.participantType.id==$pt) | .id' "$OUT" | head -1)
if [ -z "$TPL_ID" ]; then
  body=$(jq -n --arg pt "$PT_ID" --arg mime "$PDF_ID" '{participantType:{id:$pt}, description:"Data provider onboarding",
    documentTemplates:[{name:"Registration", description:"Company registration", mandatory:true, mimeType:{id:$mime}}],
    identityAttributes:[{code:"DATA_PROVIDER"}], expirationTimeframe:1000, expirationTimeframeTimeUnit:"YEAR",
    applicationInstructions:"Upload the company registration as PDF."}')
  code=$(call POST "$MGT/v1/onboardingProcedureTemplates" "$MANAGER" "$body")
  check "create template" "$code" 201
  TPL_ID=$(jq -r .id "$OUT")
fi

echo "Applicant1: create, upload, submit"
body=$(jq -n --arg pt "$PT_ID" --arg org "Smoke Org $RUN" '{participantType:{id:$pt}, organization:$org, contactEmail:"smoke@example.com"}')
code=$(call POST "$APP/tier1/v2/onboardingRequests" "$APPLICANT" "$body")
check "create onboarding request" "$code" 201
RID=$(jq -r .id "$OUT")
DOC_ID=$(jq -r '.documents[0].id' "$OUT")
PDF_B64=$(printf '%%PDF-1.4\n1 0 obj << /Type /Catalog >> endobj\ntrailer << /Root 1 0 R >>\n%%%%EOF\n' | base64 | tr -d '\n')
body=$(jq -n --arg id "$DOC_ID" --arg c "$PDF_B64" '{id:$id, filename:"registration.pdf", content:$c}')
code=$(call PATCH "$APP/v1/onboardingRequests/$RID/documents" "$APPLICANT" "$body")
check "upload document" "$code" 200
code=$(call POST "$APP/v1/onboardingRequests/$RID/submit" "$APPLICANT")
check "submit" "$code" 200
status=""
for _ in $(seq 1 30); do
  call GET "$APP/v1/onboardingRequests/$RID" "$APPLICANT" >/dev/null
  status=$(jq -r .status.value "$OUT")
  [ "$status" = "IN_REVIEW" ] && break
  sleep 1
done
check "request reaches IN_REVIEW" "$status" IN_REVIEW

echo "Notary1: list and approve; other1 and no token"
code=$(call GET "$MGT/v1/onboardingRequests?status=IN_REVIEW&size=100&sort=creationTimestamp,DESC" "$NOTARY")
check "notary lists requests" "$code" 200
found=$(jq -r --arg id "$RID" '[.content[] | select(.id==$id)] | length' "$OUT")
check "request is in the notary list" "$found" 1
code=$(call POST "$MGT/v1/onboardingRequests/$RID/approve" "$NOTARY")
check "notary approves" "$code" 200
check "status APPROVED" "$(jq -r .status.value "$OUT")" APPROVED
PID=$(jq -r .participantId "$OUT")
code=$(call GET "$MGT/v1/onboardingRequests" "$OTHER")
check "other1 gets 403 on the request list" "$code" 403
code=$(call GET "$MGT/v1/onboardingRequests" "")
check "no token gets 401" "$code" 401

echo "Applicant1: CSR upload and certificate download twice (D78)"
CSR=$(openssl req -new -newkey ec -pkeyopt ec_paramgen_curve:P-256 -nodes -keyout /dev/null -subj "/CN=smoke-$RUN/O=Smoke" 2>/dev/null)
body=$(jq -n --arg csr "$CSR" '{csr:$csr}')
code=$(call PUT "$IDP/tier1/v2/participants/$PID/csr" "$APPLICANT" "$body")
check "upload CSR" "$code" 201
creates_before=$(curl -s -X POST "$STUBS/__admin/requests/count" -H 'Content-Type: application/json' \
  -d "{\"method\":\"POST\",\"urlPath\":\"/tier1/v2/participants/$PID/credentials\"}" | jq .count)
code=$(call POST "$IDP/tier1/v2/participants/$PID/credentials" "$APPLICANT" '{"reason":"First download"}')
check "issue credential" "$code" 200
CRED=$(jq -r .credentialId "$OUT")
jq -r .content "$OUT" > "$OUT.pem1"
code=$(call PATCH "$APP/v1/onboardingRequests/$RID" "$APPLICANT" "$(jq -n --arg c "$CRED" '{credentialId:$c}')")
check "link credential to the request" "$code" 200
check "credentialId stored" "$(jq -r .credentialId "$OUT")" "$CRED"
code=$(call GET "$APP/v1/onboardingRequests/$RID" "$APPLICANT")
STORED=$(jq -r .credentialId "$OUT")
code=$(call GET "$IDP/tier1/v2/credentials/$STORED" "$APPLICANT")
check "second download by credentialId" "$code" 200
jq -r .content "$OUT" > "$OUT.pem2"
if cmp -s "$OUT.pem1" "$OUT.pem2" && grep -q "BEGIN CERTIFICATE" "$OUT.pem1"; then ok "certificate.pem identical both times"; else ko "certificate.pem differs"; fi
creates_after=$(curl -s -X POST "$STUBS/__admin/requests/count" -H 'Content-Type: application/json' \
  -d "{\"method\":\"POST\",\"urlPath\":\"/tier1/v2/participants/$PID/credentials\"}" | jq .count)
check "one credential issued for two downloads" "$((creates_after - creates_before))" 1

echo "Mails through Apprise to Mailpit (D20)"
MAIL=${MAIL_API_URL:-http://localhost:8395}
subj() { curl -s --get "$MAIL/api/v1/search" --data-urlencode "query=to:$1 subject:\"Smoke Org $RUN\"" \
  | jq -r '[.messages[].Subject] | join(" / ")'; }
got=""
for _ in $(seq 1 15); do got=$(subj applicant1@example.org); [[ "$got" == *APPROVED* ]] && break; sleep 1; done
check "applicant1 gets the APPROVED mail" "$([[ "$got" == *APPROVED* ]] && echo yes || echo "no: $got")" yes
got=$(subj notary1@example.org)
check "notary1 gets the Ready for Review mail" "$([[ "$got" == *"Ready for Review"* ]] && echo yes || echo "no: $got")" yes

echo "Threat model R1: the business log records the approval with the actor"
sleep 1
rec=$(docker compose -p ob-factory-run4 logs --no-log-prefix backend 2>/dev/null \
  | jq -cR --arg id "$RID" 'fromjson? | select(.businessOperation=="onboarding_request_status_change"
      and .onboarding_request_id==$id and .new_status=="APPROVED")' | tail -1)
check "business log: APPROVED by a USER with user_id" "$(echo "$rec" | jq -r '"\(.actor) \(.previous_status) \(.user_id != null)"')" "USER IN_REVIEW true"

echo "Threat model S1: the backend port is bound to the loopback interface only"
bind=$(docker compose -p ob-factory-run4 port backend 8080 2>/dev/null || true)
check "backend published on loopback only" "${bind%%:*}" "127.0.0.1"
LAN=$(ipconfig getifaddr en0 2>/dev/null || hostname -I 2>/dev/null | awk '{print $1}' || true)
if [ -n "$LAN" ]; then
  code=$(curl -s -o /dev/null -m 3 -w '%{http_code}' "http://$LAN:8397/v1/participantTypes" || true)
  check "backend not reachable on $LAN:8397" "$code" "000"
fi

echo "Result: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
