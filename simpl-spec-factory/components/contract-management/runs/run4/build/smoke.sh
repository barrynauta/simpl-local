#!/usr/bin/env bash
# Smoke test of the main flow (build profile finish line). Needs curl and python3. Exit 0 = all checks passed.
set -euo pipefail
API=${API_URL:-http://localhost:8590/contract/v1}
UI=${UI_BACKEND_URL:-http://localhost:8591/contract-ui/v1}
TOKEN_URL=${TOKEN_URL:-http://localhost:8593/realms/simpl/protocol/openid-connect/token}
STUBS=${STUBS_URL:-http://localhost:8596}
PW=${USER_PASSWORD:-Password1!}
CONNECTOR_KEY=${CM_API_KEY_CONNECTOR:-test-key-connector}
FAILS=0

json() { python3 -c "import sys,json; d=json.load(sys.stdin); print(eval('d'+sys.argv[1]))" "$1"; }
token() {
  curl -s -X POST "$TOKEN_URL" -d grant_type=password -d client_id=contract-manager-ui \
    --data-urlencode "username=$1" --data-urlencode "password=$PW" | json "['access_token']"
}
check() {
  if [ "$2" = "$3" ]; then echo "ok   $1"; else echo "FAIL $1: expected $2, got $3"; FAILS=$((FAILS + 1)); fi
}
call() { curl -s -o /tmp/smoke.body -w '%{http_code}' "$@"; }

WRITER=$(token cm-writer)
READER=$(token cm-reader)
check "tokens for cm-writer and cm-reader" "true" "$([ -n "$WRITER" ] && [ -n "$READER" ] && echo true)"

RUN=$(python3 -c 'import uuid; print(uuid.uuid4())')
P="smoke-p-$RUN"; C="smoke-c-$RUN"; AGREEMENT=$(python3 -c 'import uuid; print(uuid.uuid4())')
ASSET="asset-$RUN"; CONSUMER="did:web:consumer.smoke.test"; PROVIDER="did:web:participant.counterparty.test"
HR='<table><tr><td>Resource</td><td>Smoke</td></tr></table>'
HASH=$(printf '%s' "$HR" | shasum -a 256 | cut -d' ' -f1)

# Provider side: existence check and create, connector API key.
code=$(call -X POST "$API/agreements/$P/search" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' \
  -d "{\"consumerId\":\"$CONSUMER\",\"assetId\":\"$ASSET\"}")
check "existence check answers 200" 200 "$code"
check "no active usage contract found" False "$(json "['activeContractFound']" < /tmp/smoke.body)"
code=$(call -X POST "$API/credentials/agreements/$AGREEMENT/definitions/def-smoke/create" -H "X-Api-Key: $CONNECTOR_KEY" \
  -H 'Content-Type: application/json' -d "{\"contractNegotiationId\":\"$P\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"humanReadable\":\"$HR\",\"hash\":\"$HASH\",\"resourceName\":\"Smoke resource\"}")
check "create offer answers 201 CREATED" "201 CREATED" "$code $(json "['status']" < /tmp/smoke.body)"

# Consumer side: the offer arrives, the UI backend lists it, cm-writer accepts.
code=$(call -X POST "$API/contractOffers/$C" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' \
  -d "{\"humanReadable\":\"$HR\",\"hash\":\"$HASH\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"contractAgreementId\":\"$AGREEMENT\"}")
check "offer receipt answers 200" 200 "$code"
code=$(call "$UI/contractOffers?size=100" -H "Authorization: Bearer $WRITER")
check "UI backend lists the offer" "200 CREATED" "$code $(python3 -c "import json,sys; print([i['status'] for i in json.load(open('/tmp/smoke.body'))['items'] if i['contractNegotiationId']=='$C'][0])")"
code=$(call -X PATCH "$UI/contractOffers/$C/ACCEPTED" -H "Authorization: Bearer $WRITER")
check "cm-writer accepts the offer" "200 ACCEPTED" "$code $(json "['status']" < /tmp/smoke.body)"
code=$(call "$API/usageContracts/$C" -H "Authorization: Bearer $WRITER")
check "Consumer side is FINALIZING after accept" "200 FINALIZING" "$code $(json "['establishmentStatus']" < /tmp/smoke.body)"
signed=$(curl -s "$STUBS/connector/__calls" | python3 -c "import sys,json; print(sum(1 for c in json.load(sys.stdin) if c['path']=='/signed/$C/true'))")
check "connector received /signed/{id}/true" 1 "$signed"

# The Provider's signed usage contract reaches the Consumer side: validation SUCCESS, FINALIZED, ACTIVE.
SUBJECT="{\"contractNegotiationId\":\"$C\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"offerHash\":\"$HASH\",\"contractAgreementId\":\"$AGREEMENT\"}"
VC=$(curl -s -X POST "$STUBS/vc-issuer/credentials" -H 'Content-Type: application/json' -d "{\"credentialSubject\":$SUBJECT}")
SIGNED=$(curl -s -X POST "$STUBS/signer/signatures" -H 'Content-Type: application/json' -d "$VC")
curl -s -X DELETE "$STUBS/signer/__calls" > /dev/null; curl -s -X DELETE "$STUBS/vc-issuer/__calls" > /dev/null
code=$(call -X PUT "$API/verifications/$C" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' -d "$SIGNED")
check "verification accepted" 200 "$code"
state=""
for _ in $(seq 1 20); do
  state=$(curl -s "$API/usageContracts/$C" -H "Authorization: Bearer $WRITER" | json "['establishmentStatus']+'/'+d['lifecycleStatus']")
  [ "$state" = "FINALIZED/ACTIVE" ] && break
  sleep 0.5
done
check "usage contract reaches FINALIZED and ACTIVE" "FINALIZED/ACTIVE" "$state"

# Security: cm-reader may not change (403), no token (401).
code=$(call -X POST "$API/usageContracts/$C/actions" -H "Authorization: Bearer $READER" -H 'Content-Type: application/json' \
  -d '{"action":"REQUEST_REVOCATION","reason":"smoke"}')
check "cm-reader gets 403 on a change" 403 "$code"
code=$(call "$API/usageContracts")
check "no token gets 401" 401 "$code"
check "401 problem type" "urn:problem-type:simpl:unauthorized" "$(json "['type']" < /tmp/smoke.body)"

if [ "$FAILS" -ne 0 ]; then echo "$FAILS smoke check(s) failed"; exit 1; fi
echo "smoke: all checks passed"
