#!/usr/bin/env bash
# Smoke test of the main flow (finish line): existence check and create on the Provider side, offer receipt on the
# Consumer side, the UI backend lists it, cm-writer accepts, both sides validate and the usage contract reaches
# FINALIZED; cm-reader gets 403 on a change; no token gets 401.
set -euo pipefail
API=${API_URL:-http://localhost:8590/contract/v1}
UI=${UI_BACKEND_URL:-http://localhost:8591/contract-ui/v1}
TOKEN_URL=${TOKEN_URL:-http://localhost:8593/realms/simpl/protocol/openid-connect/token}
STUBS=${STUBS_URL:-http://localhost:8596}
KEY=${CM_API_KEY_CONNECTOR:-test-key-connector}
PW=${USER_PASSWORD:-Password1!}
fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }
json() { python3 -c "import sys,json; d=json.load(sys.stdin); print(eval(sys.argv[1], {'d': d}))" "$1"; }
token() { curl -sf -X POST "$TOKEN_URL" --data-urlencode "grant_type=password" --data-urlencode "client_id=contract-manager-ui" \
  --data-urlencode "username=$1" --data-urlencode "password=$PW" | json "d['access_token']"; }
uuid() { python3 -c 'import uuid; print(uuid.uuid4())'; }
code() { curl -s -o /tmp/smoke.body -w '%{http_code}' "$@"; }
expect() { local want=$1; shift; local got; got=$(code "$@"); [ "$got" = "$want" ] || { cat /tmp/smoke.body >&2; fail "expected $want, got $got for $*"; }; }

WRITER=$(token cm-writer); READER=$(token cm-reader)
PN=$(uuid); CN=$(uuid); CA=$(uuid); CD="def-$(uuid)"
ASSET="asset-$(uuid)"; PROVIDER=did:web:participant.self.test; CONSUMER=did:web:participant.counterparty.test
HR='<table><tr><td>Resource</td><td>Smoke</td></tr></table>'
HASH=$(printf '%s' "$HR" | shasum -a 256 | cut -d' ' -f1)
H=(-H "X-Api-Key: $KEY" -H "Content-Type: application/json")

echo "1. existence check (Provider side)"
expect 200 -X POST "$API/agreements/$PN/search" "${H[@]}" -d "{\"consumerId\":\"$CONSUMER\",\"assetId\":\"$ASSET\"}"
[ "$(json "d['activeContractFound']" < /tmp/smoke.body)" = "False" ] || fail "active contract found"

echo "2. create the usage contract offer (Provider side)"
expect 201 -X POST "$API/credentials/agreements/$CA/definitions/$CD/create" "${H[@]}" \
  -d "{\"contractNegotiationId\":\"$PN\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"humanReadable\":\"$HR\",\"hash\":\"$HASH\",\"resourceName\":\"Smoke resource\"}"

echo "3. receive the offer (Consumer side) and list it in the UI backend"
expect 200 -X POST "$API/contractOffers/$CN" "${H[@]}" \
  -d "{\"humanReadable\":\"$HR\",\"hash\":\"$HASH\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"contractAgreementId\":\"$CA\"}"
expect 200 "$UI/contractOffers?size=100" -H "Authorization: Bearer $WRITER"
grep -q "$CN" /tmp/smoke.body || fail "offer not listed by the UI backend"

echo "4. cm-reader may not accept (403); no token gives 401"
expect 403 -X PATCH "$UI/contractOffers/$CN/ACCEPTED" -H "Authorization: Bearer $READER"
expect 401 "$API/usageContracts"
expect 403 -X POST "$API/usageContracts/$CN/actions" -H "Authorization: Bearer $READER" -H "Content-Type: application/json" -d '{"action":"SUSPEND","reason":"x"}'

echo "5. cm-writer accepts"
expect 200 -X PATCH "$UI/contractOffers/$CN/ACCEPTED" -H "Authorization: Bearer $WRITER"
[ "$(json "d['status']" < /tmp/smoke.body)" = "ACCEPTED" ] || fail "offer not ACCEPTED"

vc() { # issue and sign a usage contract VC through the stubs: $1 = credentialSubject JSON
  curl -sf -X POST "$STUBS/vc-issuer/credentials" -H "Content-Type: application/json" -d "{\"credentialSubject\":$1}" \
    | curl -sf -X POST "$STUBS/signer/signatures" -H "Content-Type: application/json" -d @-; }
poll() { # $1 = id, $2 = python condition on d
  for _ in $(seq 1 40); do
    curl -s "$API/usageContracts/$1" -H "Authorization: Bearer $WRITER" > /tmp/smoke.poll
    if [ "$(json "$2" < /tmp/smoke.poll 2>/dev/null)" = "True" ]; then return 0; fi; sleep 0.5; done
  cat /tmp/smoke.poll >&2; fail "condition $2 not reached for $1"; }

echo "6. Provider validates the Consumer-signed usage contract offer and signs"
CVC=$(vc "{\"contractNegotiationId\":\"$PN\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"offerHash\":\"$HASH\"}")
expect 200 -X PUT "$API/verifications/$PN" "${H[@]}" -d "$CVC"
poll "$PN" "d.get('validation',{}).get('result')=='SUCCESS' and 'providerSignatureDate' in d"

echo "7. Consumer validates the signed usage contract and becomes FINALIZED"
PVC=$(vc "{\"contractNegotiationId\":\"$CN\",\"assetId\":\"$ASSET\",\"providerId\":\"$PROVIDER\",\"consumerId\":\"$CONSUMER\",\"offerHash\":\"$HASH\",\"contractAgreementId\":\"$CA\"}")
expect 200 -X PUT "$API/verifications/$CN" "${H[@]}" -d "$PVC"
poll "$CN" "d['establishmentStatus']=='FINALIZED' and d['lifecycleStatus']=='ACTIVE'"

echo "8. Consumer confirmation finalises the Provider side"
expect 200 -X PATCH "$API/agreements/$CA/definitions/$CD/status" "${H[@]}" -d '{"status":"FINALIZED"}'
poll "$PN" "d['establishmentStatus']=='FINALIZED' and d['lifecycleStatus']=='ACTIVE'"
expect 200 "$API/agreements/$CA" -H "X-Api-Key: $KEY"
[ "$(json "d['status']" < /tmp/smoke.body)" = "FINALIZED" ] || fail "agreement not FINALIZED"

echo "9. connector stub received /signed/$CN/true"
curl -sf "$STUBS/connector/__calls" | grep -q "/signed/$CN/true" || fail "no /signed/true call"
echo "SMOKE OK"
