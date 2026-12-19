#!/usr/bin/env bash
# Smoke test of the main flow (build profile finish line). Needs curl and python3. Exit code 0 when all checks pass.
set -euo pipefail
API=${API_URL:-http://localhost:8590/contract/v1}
UI=${UI_BACKEND_URL:-http://localhost:8591/contract-ui/v1}
TOKEN_URL=${TOKEN_URL:-http://localhost:8593/realms/simpl/protocol/openid-connect/token}
STUBS=${STUBS_URL:-http://localhost:8596}
PASSWORD=${USER_PASSWORD:-Password1!}
CONNECTOR_KEY=${CM_API_KEY_CONNECTOR:-test-key-connector}
FAILED=0

json() { python3 -c "import sys,json; d=json.load(sys.stdin); print(eval(sys.argv[1]))" "$1"; }
token() { curl -sf -X POST "$TOKEN_URL" -d grant_type=password -d client_id=contract-manager-ui \
  --data-urlencode "username=$1" --data-urlencode "password=$PASSWORD" | json "d['access_token']"; }
check() { if [ "$2" = "$3" ]; then echo "PASS $1"; else echo "FAIL $1: expected $3, got $2"; FAILED=1; fi; }
call() { curl -s -o /tmp/smoke-body -w '%{http_code}' "$@"; }

WRITER=$(token cm-writer)
READER=$(token cm-reader)
NEG=smoke-$(python3 -c 'import uuid;print(uuid.uuid4())')
AGR=$(python3 -c 'import uuid;print(uuid.uuid4())')
CONSUMER=did:web:participant.counterparty.test
ASSET=asset-smoke-$RANDOM
HTML='<table><tr><td>Resource</td><td>Smoke</td></tr></table>'
HASH=$(printf '%s' "$HTML" | shasum -a 256 | cut -d' ' -f1)

# 1. Provider side: the connector runs the existence check and creates the offer.
code=$(call -X POST "$API/agreements/$NEG-p/search" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' \
  -d "{\"consumerId\":\"$CONSUMER\",\"assetId\":\"$ASSET\"}")
check "existence check 200" "$code" 200
check "no active contract" "$(json "d['activeContractFound']" < /tmp/smoke-body)" False
code=$(call -X POST "$API/credentials/agreements/$AGR/definitions/def-1/create" -H "X-Api-Key: $CONNECTOR_KEY" \
  -H 'Content-Type: application/json' -d "{\"contractNegotiationId\":\"$NEG-p\",\"assetId\":\"$ASSET\",\"providerId\":\"did:web:participant.self.test\",\"consumerId\":\"$CONSUMER\",\"humanReadable\":\"$HTML\",\"hash\":\"$HASH\"}")
check "create offer 201" "$code" 201

# 2. Consumer side: the offer arrives, the UI backend lists it, cm-writer accepts.
code=$(call -X POST "$API/contractOffers/$NEG" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' \
  -d "{\"humanReadable\":\"$HTML\",\"hash\":\"$HASH\",\"assetId\":\"$ASSET\",\"providerId\":\"did:web:participant.self.test\",\"consumerId\":\"$CONSUMER\",\"contractAgreementId\":\"$AGR\"}")
check "offer receipt 200" "$code" 200
code=$(call "$UI/contractOffers?size=100" -H "Authorization: Bearer $WRITER")
check "UI backend lists offers 200" "$code" 200
check "offer listed as CREATED" "$(json "[i['status'] for i in d['items'] if i['contractNegotiationId']=='$NEG'][0]" < /tmp/smoke-body)" CREATED
code=$(call -X PATCH "$UI/contractOffers/$NEG/ACCEPTED" -H "Authorization: Bearer $READER")
check "cm-reader cannot accept (403)" "$code" 403
code=$(call -X PATCH "$UI/contractOffers/$NEG/ACCEPTED" -H "Authorization: Bearer $WRITER")
check "cm-writer accepts 200" "$code" 200
check "copy ACCEPTED" "$(json "d['status']" < /tmp/smoke-body)" ACCEPTED

# 3. The Consumer's signed offer goes to the Provider side; validation and Provider signing run.
CONSUMER_VC=$(curl -s "$STUBS/connector/__calls" | python3 -c "
import sys,json
calls=json.load(sys.stdin)['calls']
c=[x for x in calls if x['path']=='/connector/notifications/$NEG' and x['body'] and x['body'].get('type')=='USAGE_CONTRACT_OFFER_SIGNED']
print(json.dumps(c[-1]['body']['payload']['credential']) if c else '')")
for _ in $(seq 1 20); do [ -n "$CONSUMER_VC" ] && break; sleep 0.5; CONSUMER_VC=$(curl -s "$STUBS/connector/__calls" | python3 -c "
import sys,json
calls=json.load(sys.stdin)['calls']
c=[x for x in calls if x['path']=='/connector/notifications/$NEG' and x['body'] and x['body'].get('type')=='USAGE_CONTRACT_OFFER_SIGNED']
print(json.dumps(c[-1]['body']['payload']['credential']) if c else '')"); done
check "signed offer notified to the connector" "$([ -n "$CONSUMER_VC" ] && echo yes || echo no)" yes
PROVIDER_VC_SUBJECT=$(printf '%s' "$CONSUMER_VC" | python3 -c "
import sys,json; vc=json.load(sys.stdin); s=vc['credentialSubject']; s['contractNegotiationId']='$NEG-p'; vc['credentialSubject']=s; print(json.dumps(vc))")
code=$(call -X PUT "$API/verifications/$NEG-p" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' -d "$PROVIDER_VC_SUBJECT")
check "Provider verification accepted 200" "$code" 200
for _ in $(seq 1 20); do
  call "$API/usageContracts/$NEG-p" -H "Authorization: Bearer $WRITER" >/dev/null
  [ -n "$(json "d.get('providerSignatureDate','')" < /tmp/smoke-body)" ] && break; sleep 0.5
done
check "Provider validation SUCCESS" "$(json "d['validation']['result']" < /tmp/smoke-body)" SUCCESS
code=$(call "$API/agreements/$AGR/file" -H "X-Api-Key: $CONNECTOR_KEY")
check "Provider VC retrievable" "$code" 200
PROVIDER_VC=$(cat /tmp/smoke-body)

# 4. The signed usage contract reaches the Consumer side; it validates and confirms; the Provider side finalises.
code=$(call -X PUT "$API/verifications/$NEG" -H "X-Api-Key: $CONNECTOR_KEY" -H 'Content-Type: application/json' \
  -d "$(printf '%s' "$PROVIDER_VC" | python3 -c "import sys,json; vc=json.load(sys.stdin); vc['credentialSubject']['contractNegotiationId']='$NEG'; print(json.dumps(vc))")")
check "Consumer verification accepted 200" "$code" 200
for _ in $(seq 1 20); do
  call "$API/usageContracts/$NEG" -H "Authorization: Bearer $READER" >/dev/null
  [ "$(json "d['establishmentStatus']" < /tmp/smoke-body)" = FINALIZED ] && break; sleep 0.5
done
check "Consumer side FINALIZED" "$(json "d['establishmentStatus']" < /tmp/smoke-body)" FINALIZED
check "Consumer side ACTIVE" "$(json "d['lifecycleStatus']" < /tmp/smoke-body)" ACTIVE
code=$(call -X PATCH "$API/agreements/$AGR/definitions/def-1/status" -H "X-Api-Key: $CONNECTOR_KEY" \
  -H 'Content-Type: application/json' -d '{"status":"FINALIZED"}')
check "Provider confirmation 200" "$code" 200
check "Provider side FINALIZED" "$(json "d['status']" < /tmp/smoke-body)" FINALIZED

# 5. Access control.
code=$(call -X POST "$API/usageContracts/$NEG/actions" -H "Authorization: Bearer $READER" -H 'Content-Type: application/json' \
  -d '{"action":"REQUEST_REVOCATION","reason":"smoke"}')
check "cm-reader gets 403 on a change" "$code" 403
code=$(call "$API/usageContracts")
check "no token gives 401" "$code" 401

[ "$FAILED" = 0 ] && echo "SMOKE OK" || { echo "SMOKE FAILED"; exit 1; }
