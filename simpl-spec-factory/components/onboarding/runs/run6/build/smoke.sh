#!/usr/bin/env bash
# Smoke test through the Tier 1 gateway (finish line): applicant1 creates a request, adds a document and submits;
# notary1 lists and approves it; other1 gets 403 on the list; no token gets 401. Then the credential feature of D78:
# applicant1 uploads a CSR and downloads certificate.pem twice, the second time without a new credential.
set -euo pipefail
GW=${GATEWAY_URL:-http://localhost:8396}
APP=$GW/onboardingApplicantApi
MGT=$GW/onboardingManagementApi
IDP=$GW/identityApplicantApi
STUBS=${STUBS_URL:-http://localhost:8390}
OUT=${SMOKE_OUT:-$(mktemp -d)}
RID=$(date +%s)-$RANDOM

j() { python3 -c "import json,sys; d=json.load(sys.stdin); print(eval(sys.argv[1], {'d': d}))" "$1"; }
fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }
token() { # realm user
  curl -fsS "$GW/auth/realms/$1/protocol/openid-connect/token" \
    -d grant_type=password -d client_id=onboarding-tests -d "username=$2" -d "password=$2-Pass1!" | j "d['access_token']"
}
# call METHOD URL TOKEN [BODY]: sets CODE; the answer is in $OUT/body (read it with body)
call() {
  local args=(-sS -o "$OUT/body" -w '%{http_code}' -X "$1" "$2")
  if [ -n "${3:-}" ]; then args+=(-H "Authorization: Bearer $3"); fi
  if [ -n "${4:-}" ]; then args+=(-H 'Content-Type: application/json' --data-binary "$4"); fi
  CODE=$(curl "${args[@]}")
}
body() { cat "$OUT/body"; }
expect() { [ "$CODE" = "$1" ] || fail "$2: expected $1, got $CODE: $(head -c 300 "$OUT/body")"; echo "ok  $2 ($CODE)"; }

A=$(token onboarding applicant1)
N=$(token authority notary1)
M=$(token authority manager1)
O=$(token authority other1)

# Known state, whatever ran before (fuzzing changes data): an application/pdf MIME type, and a CONSUMER template with
# one mandatory PDF upload and no validation rules.
call GET "$APP/v1/participantTypes" ""; TYPES=$(body)
expect 200 "participant types"
TYPE_ID=$(echo "$TYPES" | j "[t['id'] for t in d if t['value']=='CONSUMER'][0]")
call GET "$MGT/v1/mimeTypes?size=100" "$M"; expect 200 "mime type list"
MIME=$(body | j "([m['id'] for m in d['content'] if m['value']=='application/pdf'] + [''])[0]")
if [ -z "$MIME" ]; then
  call POST "$MGT/v1/mimeTypes" "$M" '{"value":"application/pdf","description":"PDF document"}'
  expect 201 "create the PDF mime type"; MIME=$(body | j "d['id']")
fi
call GET "$MGT/v1/onboardingProcedureTemplates" "$M"; TEMPLATES=$(body)
expect 200 "template list"
TPL=$(echo "$TEMPLATES" | j "([t['id'] for t in d if t['participantType']['id']=='$TYPE_ID'] + [''])[0]")
DOCID=$(echo "$TEMPLATES" | j "([x['id'] for t in d if t['participantType']['id']=='$TYPE_ID' for x in t['documentTemplates'] if x['type']=='UPLOAD'] + [''])[0]")
DOCREF=""; [ -n "$DOCID" ] && DOCREF="\"id\":\"$DOCID\","
TBODY="{\"participantType\":{\"id\":\"$TYPE_ID\"},\"description\":\"Consumer onboarding\",\"documentTemplates\":[{$DOCREF\"name\":\"Statute\",\"description\":\"Company statute\",\"mandatory\":true,\"mimeType\":{\"id\":\"$MIME\"},\"type\":\"UPLOAD\"}],\"identityAttributes\":[],\"expirationTimeframe\":1000,\"expirationTimeframeTimeUnit\":\"DAY\"}"
if [ -z "$TPL" ]; then
  call POST "$MGT/v1/onboardingProcedureTemplates" "$M" "$TBODY"; expect 201 "create template"; TPL=$(body | j "d['id']")
else
  call PUT "$MGT/v1/onboardingProcedureTemplates/$TPL" "$M" "$TBODY"; expect 200 "reset template"
fi
call PUT "$MGT/v1/onboardingProcedureTemplates/$TPL/validationRules" "$M" '{"content":[]}'
expect 200 "clear validation rules"

call POST "$APP/tier1/v2/onboardingRequests" "$A" "{\"organization\":\"Smoke $RID\",\"contactEmail\":\"smoke@example.org\",\"participantType\":{\"id\":\"$TYPE_ID\"}}"; R=$(body)
expect 201 "applicant1 creates a request"
ID=$(echo "$R" | j "d['id']")
PDF=$(printf '%%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%%%EOF\n' | base64 | tr -d '\n')
for DOC in $(echo "$R" | j "' '.join(x['id'] for x in d['documents'] if x['type']=='UPLOAD' and (x['mandatory'] or x is d['documents'][0]))"); do
  call PATCH "$APP/v1/onboardingRequests/$ID/documents" "$A" "{\"id\":\"$DOC\",\"filename\":\"statute.pdf\",\"content\":\"$PDF\"}" 
  expect 200 "applicant1 adds a document"
done
call POST "$APP/v1/onboardingRequests/$ID/submit" "$A"
expect 200 "applicant1 submits"

STATUS=""
for _ in $(seq 1 60); do
  call GET "$MGT/v1/onboardingRequests/$ID" "$N"; STATUS=$(body | j "d['status']['value']")
  [ "$STATUS" = "EVALUATING" ] || break
  sleep 1
done
call GET "$MGT/v1/onboardingRequests?organization=Smoke%20$RID" "$N"; LIST=$(body)
expect 200 "notary1 lists requests"
[ "$(echo "$LIST" | j "len([x for x in d['content'] if x['id']=='$ID'])")" = "1" ] || fail "request not in the notary list"
if [ "$STATUS" = "IN_REVIEW" ]; then
  call POST "$MGT/v1/onboardingRequests/$ID/approve" "$N" 
  expect 200 "notary1 approves"
elif [ "$STATUS" != "APPROVED" ]; then
  fail "request is $STATUS after submit"
fi
call GET "$APP/v1/onboardingRequests/$ID" "$A"; PID=$(body | j "d['participantId']")
expect 200 "applicant1 reads the approved request"

call GET "$MGT/v1/onboardingRequests" "$O"
expect 403 "other1 on the request list"
call GET "$MGT/v1/onboardingRequests" ""
expect 401 "no token on the request list"

# D78: CSR upload, then certificate.pem twice; the second download issues no new credential.
curl -fsS -X POST "$STUBS/__admin/requests/remove" -H 'Content-Type: application/json' \
  -d "{\"method\":\"POST\",\"urlPath\":\"/tier1/v2/participants/$PID/credentials\"}" >/dev/null || true
call PUT "$IDP/tier1/v2/participants/$PID/csr" "$A" '{"csr":"-----BEGIN CERTIFICATE REQUEST-----\nsmoke\n-----END CERTIFICATE REQUEST-----\n"}'
expect 201 "applicant1 uploads a CSR"
call GET "$IDP/tier1/v2/participants/$PID/credentials" "$A"; CREDS=$(body)
expect 200 "applicant1 reads the credentials"
[ "$(echo "$CREDS" | j "'installedCSR' in d")" = "True" ] || fail "no installedCSR after the CSR upload"
call POST "$IDP/tier1/v2/participants/$PID/credentials" "$A" '{"reason":"Onboarding credential"}'; CRED=$(body)
expect 200 "applicant1 issues the credential (first download)"
CID=$(echo "$CRED" | j "d['credentialId']")
echo "$CRED" | j "d['content']" > "$OUT/certificate.pem"
call PATCH "$APP/v1/onboardingRequests/$ID" "$A" "{\"credentialId\":\"$CID\"}"
expect 200 "applicant1 links the credential"
call GET "$IDP/tier1/v2/credentials/$CID" "$A"; body | j "d['content']" > "$OUT/certificate-2.pem"
expect 200 "applicant1 downloads certificate.pem again"
cmp -s "$OUT/certificate.pem" "$OUT/certificate-2.pem" || fail "second download differs"
POSTS=$(curl -fsS -X POST "$STUBS/__admin/requests/count" -H 'Content-Type: application/json' \
  -d "{\"method\":\"POST\",\"urlPath\":\"/tier1/v2/participants/$PID/credentials\"}" | j "d['count']")
[ "$POSTS" = "1" ] || fail "expected one credential issuance, saw $POSTS"
echo "ok  second download issued no new credential"
grep -q "BEGIN CERTIFICATE" "$OUT/certificate.pem" || fail "certificate.pem has no certificate"
# S1 (threat model): the backend port 8397 is bound to 127.0.0.1 only (build profile E5: one port).
echo "SMOKE PASSED (request $ID, participant $PID, files in $OUT)"
