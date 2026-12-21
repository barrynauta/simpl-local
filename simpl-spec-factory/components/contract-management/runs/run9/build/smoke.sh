#!/usr/bin/env bash
# Smoke test of the finish line: the main flow of the decisions end to end on the running stack,
# plus 401 without a token and 403 for a user without the role. Needs curl, jq and python3.
set -euo pipefail

API=${API_URL:-http://localhost:8590/contract/v1}
UI=${UI_BACKEND_URL:-http://localhost:8591/contract-ui/v1}
TOKEN_URL=${TOKEN_URL:-http://localhost:8593/realms/simpl/protocol/openid-connect/token}
STUBS=${STUBS_URL:-http://localhost:8596}
PASSWORD=${USER_PASSWORD:-Password1!}
CONNECTOR_KEY=${CM_API_KEY_CONNECTOR:-test-key-connector}

fail() { echo "SMOKE FAIL: $*" >&2; exit 1; }
pass() { echo "ok - $*"; }
token() {
  curl -sf -d grant_type=password -d client_id=contract-manager-ui -d "username=$1" --data-urlencode "password=$PASSWORD" "$TOKEN_URL" | jq -r .access_token
}
# status BODYFILE METHOD URL [curl args...]
call() {
  local out=$1 method=$2 url=$3; shift 3
  curl -s -o "$out" -w '%{http_code}' -X "$method" "$url" "$@"
}
expect() { [ "$1" = "$2" ] || { cat "$TMP/body" >&2 || true; fail "$3: expected $2, got $1"; }; pass "$3 ($1)"; }
uuid() { python3 -c 'import uuid; print(uuid.uuid4())'; }

TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
WRITER=$(token cm-writer)
READER=$(token cm-reader)
[ -n "$WRITER" ] && [ "$WRITER" != null ] || fail "no token for cm-writer"

RUN=$(python3 -c 'import uuid; print(uuid.uuid4().hex[:12])')
PROVIDER_ID="smoke-p-$RUN"          # Provider-side contractNegotiationId
CONSUMER_ID="smoke-c-$RUN"          # Consumer-side contractNegotiationId (one instance holds both sides, D2)
AGREEMENT=$(uuid)
ASSET="asset-$RUN"
CONSUMER="did:web:participant.counterparty.test"
PROVIDER="did:web:participant.self.test"
HTML='<table><tr><td>Resource</td><td>Smoke</td></tr></table>'
HASH=$(printf '%s' "$HTML" | shasum -a 256 | cut -d' ' -f1)
J=(-H 'Content-Type: application/json')
K=(-H "X-Api-Key: $CONNECTOR_KEY")

# 1. Existence check (D11) and offer creation (D12, D38) on the Provider side
s=$(call "$TMP/body" POST "$API/agreements/$PROVIDER_ID/search" "${K[@]}" "${J[@]}" \
  -d "{\"consumerId\":\"$CONSUMER\",\"assetId\":\"$ASSET\"}")
expect "$s" 200 "existence check"
[ "$(jq -r .activeContractFound "$TMP/body")" = false ] || fail "active contract found"
s=$(call "$TMP/body" POST "$API/credentials/agreements/$AGREEMENT/definitions/def-$RUN/create" "${K[@]}" "${J[@]}" \
  -d "$(jq -n --arg id "$PROVIDER_ID" --arg a "$ASSET" --arg p "$PROVIDER" --arg c "$CONSUMER" --arg h "$HTML" --arg x "$HASH" \
    '{contractNegotiationId:$id, assetId:$a, providerId:$p, consumerId:$c, humanReadable:$h, hash:$x, resourceName:"Smoke resource"}')")
expect "$s" 201 "create usage contract offer"

# 2. Offer receipt on the Consumer side; the UI backend lists it
s=$(call "$TMP/body" POST "$API/contractOffers/$CONSUMER_ID" "${K[@]}" "${J[@]}" \
  -d "$(jq -n --arg a "$ASSET" --arg p "$PROVIDER" --arg c "$CONSUMER" --arg h "$HTML" --arg x "$HASH" \
    '{humanReadable:$h, hash:$x, assetId:$a, providerId:$p, consumerId:$c, providerName:"Smoke provider"}')")
expect "$s" 200 "offer received on the Consumer side"
s=$(call "$TMP/body" GET "$UI/contractOffers?size=100" -H "Authorization: Bearer $WRITER")
expect "$s" 200 "UI backend lists offers"
jq -e --arg id "$CONSUMER_ID" '.items[] | select(.contractNegotiationId==$id and .status=="CREATED")' "$TMP/body" >/dev/null \
  || fail "offer not listed as CREATED"

# 3. cm-reader cannot accept (403); no token gives 401
s=$(call "$TMP/body" PATCH "$UI/contractOffers/$CONSUMER_ID/ACCEPTED" -H "Authorization: Bearer $READER")
expect "$s" 403 "cm-reader accept refused"
s=$(call "$TMP/body" PATCH "$UI/contractOffers/$CONSUMER_ID/ACCEPTED")
expect "$s" 401 "no token refused"

# 4. cm-writer accepts (D14): issue, sign, wallet, /signed/true
s=$(call "$TMP/body" PATCH "$UI/contractOffers/$CONSUMER_ID/ACCEPTED" -H "Authorization: Bearer $WRITER")
expect "$s" 200 "cm-writer accepts"
[ "$(jq -r .status "$TMP/body")" = ACCEPTED ] || fail "offer copy not ACCEPTED"
curl -sf "$STUBS/connector/__calls" | jq -e --arg id "$CONSUMER_ID" 'map(select(.path=="/signed/"+$id+"/true")) | length > 0' >/dev/null \
  || fail "connector did not receive /signed/true"
pass "connector received /signed/$CONSUMER_ID/true"

# 5. The Consumer's signed usage contract offer reaches the Provider (D39); the stub VC Issuer and
#    Signer Service make it for the Provider-side negotiation id, as the connectors would carry it.
subject() { jq -n --arg id "$1" --arg a "$ASSET" --arg p "$PROVIDER" --arg c "$CONSUMER" --arg x "$HASH" --arg ag "$2" \
  '{contractNegotiationId:$id, assetId:$a, providerId:$p, consumerId:$c, offerHash:$x} + (if $ag=="" then {} else {contractAgreementId:$ag} end)'; }
signed_vc() {
  local issued
  issued=$(curl -sf -X POST "$STUBS/vc-issuer/credentials" "${J[@]}" -d "{\"credentialSubject\":$(subject "$1" "$2")}")
  curl -sf -X POST "$STUBS/signer/signatures" "${J[@]}" -d "$issued"
}
signed_vc "$PROVIDER_ID" "" > "$TMP/consumer-vc.json"
s=$(call "$TMP/body" PUT "$API/verifications/$PROVIDER_ID" "${K[@]}" "${J[@]}" --data @"$TMP/consumer-vc.json")
expect "$s" 200 "Provider validation started"

poll() { # poll ID JQ-CONDITION
  for _ in $(seq 1 40); do
    curl -s "$API/usageContracts/$1" -H "Authorization: Bearer $WRITER" > "$TMP/uc.json"
    jq -e "$2" "$TMP/uc.json" >/dev/null && return 0
    sleep 0.5
  done
  cat "$TMP/uc.json" >&2; return 1
}
poll "$PROVIDER_ID" '.validation.result=="SUCCESS" and .providerSignatureDate != null' || fail "Provider not signed"
pass "Provider validated (SUCCESS) and signed"

# 6. The Consumer validates the signed usage contract and finalises (D16, D19, D40)
signed_vc "$CONSUMER_ID" "$AGREEMENT" > "$TMP/provider-vc.json"
s=$(call "$TMP/body" PUT "$API/verifications/$CONSUMER_ID" "${K[@]}" "${J[@]}" --data @"$TMP/provider-vc.json")
expect "$s" 200 "Consumer validation started"
poll "$CONSUMER_ID" '.establishmentStatus=="FINALIZED" and .lifecycleStatus=="ACTIVE"' || fail "Consumer not FINALIZED"
pass "Consumer side FINALIZED and ACTIVE"

# 7. The Consumer confirmation reaches the Provider: PATCH .../status FINALIZED (D40)
s=$(call "$TMP/body" PATCH "$API/agreements/$AGREEMENT/definitions/def-$RUN/status" "${K[@]}" "${J[@]}" -d '{"status":"FINALIZED"}')
expect "$s" 200 "Provider confirmation"
poll "$PROVIDER_ID" '.establishmentStatus=="FINALIZED" and .lifecycleStatus=="ACTIVE"' || fail "Provider not FINALIZED"
pass "Provider side FINALIZED and ACTIVE"

# 8. A user without CONTRACT_WRITE cannot change it; a user without token gets 401
s=$(call "$TMP/body" POST "$API/usageContracts/$PROVIDER_ID/actions" -H "Authorization: Bearer $READER" "${J[@]}" \
  -d '{"action":"SUSPEND","reason":"smoke"}')
expect "$s" 403 "cm-reader lifecycle action refused"
s=$(call "$TMP/body" GET "$API/usageContracts")
expect "$s" 401 "no token on the overview"
echo "SMOKE PASSED"
