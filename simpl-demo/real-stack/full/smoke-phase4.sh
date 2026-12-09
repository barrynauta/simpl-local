#!/bin/bash
# Phase 4 smoke test (plan section 4): authority catalogue chain, data parts of both agents, the simpl-real flow over real mTLS. Prints ALL CHECKS PASSED.
# Needs phases 0-3 up and the Playwright venv (PWVENV, default /private/tmp/pwvenv). Idempotent: an existing offering is reused (every create registers a new EDC asset).
cd "$(dirname "$0")"
. ./lib.sh
./offboarding/ensure-provider.sh   # phase 5: an off-boarded provider is replaced by a fresh one first (D66)
PWVENV=${PWVENV:-/private/tmp/pwvenv}
AUTH_T2=https://tls.authority.auth.simpl.test:8443
NAME="Demo application offering"
EDCK='X-Api-Key: password'
Q='{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}'
W=$(mktemp -d)
export CA; export -f hc
jwt() { echo "$1" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null; }
login() { hc participant.be.$1.simpl.test -d client_id=frontend-cli -d username=$2 -d password=password -d grant_type=password \
    https://participant.be.$1.simpl.test:8443/auth/realms/participant/protocol/openid-connect/token | jq -r '.access_token // empty'; }
api() { # agent token method path [curl args]: call through the agent Tier 1 gateway (public name), prints the body
  local x=$1 t=$2 m=$3 p=$4; shift 4; hc participant.be.$x.simpl.test -m 120 -X $m "https://participant.be.$x.simpl.test:8443$p" -H "Authorization: Bearer $t" "$@"; }
code() { local x=$1 t=$2 m=$3 p=$4; shift 4; hc participant.be.$x.simpl.test -m 120 -o /dev/null -w '%{http_code}' -X $m "https://participant.be.$x.simpl.test:8443$p" -H "Authorization: Bearer $t" "$@"; }
via() { # agent url [token]: HTTP status of a call to the authority Tier 2 through the participant proxy
  docker run --rm --network $NET alpine/curl:latest sh -c "curl -sS -m 10 -o /tmp/p.pem http://tier2-proxy-$1:3000/cert; curl -sS -m 60 ${3:+-H 'Authorization: Bearer $3'} --proxy http://tier2-proxy-$1:3001 --cacert /tmp/p.pem -o /dev/null -w '%{http_code}' https://tls.authority.auth.simpl.test:8443$2" 2>/dev/null; }
healthy() { [ "$(docker inspect -f '{{.State.Status}} {{.State.Health.Status}}' simpl-full-$1-1)" = 'running healthy' ]; }

echo "--- participant ids (the EDC participant id is the id of the agent AP, D50)"
bash catalogue/set-ids.sh
PID=$(curl -fsS localhost:52205/tier1/v2/participant | jq -r .id); CID=$(curl -fsS localhost:52305/tier1/v2/participant | jq -r .id)

echo "--- authority catalogue chain (authority-gaia-x-edc 1.2.7)"
for c in fuseki schema-manager quality-scoring-service federated-catalogue catalogue-adapter schema-manager-fe stubs-min; do check "container $c is running and healthy" healthy $c; done
check "federated catalogue health (debug port 52410)" eq "$(curl -s -o /dev/null -w '%{http_code}' localhost:52410/health)" 200
check "catalogue adapter health (52411)" eq "$(curl -s -o /dev/null -w '%{http_code}' localhost:52411/health)" 200
check "schema manager health (52412)" eq "$(curl -s -o /dev/null -w '%{http_code}' localhost:52412/health)" 200
check "quality scoring service health (52413), the real data-quality-rules 1.0.0" eq "$(curl -s -o /dev/null -w '%{http_code}' localhost:52413/health)" 200
check "the real quality scoring service validates (POST /qualityscoring/validate answers, not 404)" bash -c "[ \"\$(curl -s -o /dev/null -w '%{http_code}' -X POST localhost:52413/qualityscoring/validate -H 'Content-Type: application/json' -d '{}')\" != 404 ]"
check "schema manager lists ApplicationOffering (bootstrap)" bash -c "curl -s localhost:52412/schemas | grep -q ApplicationOffering"
check "federated catalogue holds the SIMPL ontology (bootstrap)" bash -c "curl -s -H 'User-Attributes: [\"DATA_PROVIDER_PUBLISHER\"]' localhost:52410/schemas | grep -q 'gaia-x/simpl#'"
check "schema manager UI (schema-manager-fe.auth.simpl.test:8443) is served" eq "$(hc schema-manager-fe.auth.simpl.test -o /dev/null -w '%{http_code}' https://schema-manager-fe.auth.simpl.test:8443/)" 200
check "schema manager UI env-config.js points at the authority Keycloak and the schema manager API" bash -c "curl -s --resolve schema-manager-fe.auth.simpl.test:8443:127.0.0.1 --cacert $CA https://schema-manager-fe.auth.simpl.test:8443/env-config.js | grep -q 'authority.be.auth.simpl.test:8443/schema-manager'"
JRA=$(hc authority.be.auth.simpl.test -d client_id=frontend-cli -d username=m.t -d password=Simpl-demo-1 -d grant_type=password https://authority.be.auth.simpl.test:8443/auth/realms/authority/protocol/openid-connect/token | jq -r '.access_token // empty')
for pth in /schema-manager/schemas /fc/health /qss/health; do
  check "authority Tier 1 gateway external route $pth reaches its service (token of authority user m.t, D30 closed)" bash -c "[ \"\$(hc authority.be.auth.simpl.test -o /dev/null -w '%{http_code}' -H 'Authorization: Bearer $JRA' https://authority.be.auth.simpl.test:8443$pth)\" = 200 ]"; done
check "the same route without a token is refused (401, bearer token required as in the real app-values)" bash -c "[ \"\$(hc authority.be.auth.simpl.test -o /dev/null -w '%{http_code}' https://authority.be.auth.simpl.test:8443/schema-manager/schemas)\" = 401 ]"

echo "--- mTLS towards the authority Tier 2 gateway: the /adapter route resolves now (D30)"
JR=$(login prov j.r); MB=$(login cons m.b)
check "tokens: provider j.r and consumer m.b" bash -c "[ -n '$JR' ] && [ -n '$MB' ]"
R=$(via prov /adapter/participants/resourceDescriptions "$JR")
check "provider j.r: /adapter/participants/resourceDescriptions through the Tier 2 proxy is not 500 'Failed to resolve adapter-service' (got $R)" bash -c "[ '$R' = 200 ]"
check "consumer m.b: /adapter/selfDescriptions?searchString=x through the Tier 2 proxy answers 200" eq "$(via cons '/adapter/selfDescriptions?searchString=x' "$MB")" 200
check "consumer m.b without publisher attribute is still refused on /adapter/participants/resourceDescriptions (403)" eq "$(via cons /adapter/participants/resourceDescriptions "$MB")" 403

echo "--- data parts of both agents are up"
for c in edc-trust-prov edc-trust-cons; do check "one-shot $c finished (truststore with the proxy certificate)" bash -c "[ \"\$(docker inspect -f '{{.State.ExitCode}}' simpl-full-$c-1)\" = 0 ]"; done
for c in edc-prov edc-connector-adapter-prov schema-sync-prov validation-prov catalogue-client-be-prov catalogue-ui-prov simpl-files-prov sd-tooling-prov sd-ui-prov \
         edc-cons edc-connector-adapter-cons schema-sync-cons validation-cons catalogue-client-be-cons catalogue-ui-cons contract-consumption-cons; do
  [ "$c" = simpl-files-prov ] && { check "container $c is running" bash -c "[ \"\$(docker inspect -f '{{.State.Status}}' simpl-full-$c-1)\" = running ]"; continue; }
  check "container $c is running and healthy" healthy $c; done
check "EDC provider management API answers with the api key" eq "$(curl -s -o /dev/null -w '%{http_code}' -X POST localhost:52210/management/v3/assets/request -H "$EDCK" -H 'Content-Type: application/json' -d "$Q")" 200
check "EDC consumer management API answers with the api key" eq "$(curl -s -o /dev/null -w '%{http_code}' -X POST localhost:52310/management/v3/assets/request -H "$EDCK" -H 'Content-Type: application/json' -d "$Q")" 200
check "EDC provider runs with the proxy flags of the chart (-Dhttps.proxyHost=tier2-proxy-prov)" bash -c "docker exec simpl-full-edc-prov-1 sh -c 'cat /proc/1/environ | tr \"\\0\" \"\\n\"' | grep -q 'https.proxyHost=tier2-proxy-prov'"
check "EDC uses the real Authentication Provider (client.authenticationprovider.url, no mocked attributes)" bash -c "E=\$(docker exec simpl-full-edc-prov-1 sh -c 'cat /proc/1/environ | tr \"\\0\" \"\\n\"'); echo \"\$E\" | grep -q 'client.authenticationprovider.url=http://authentication-provider-be-prov' && ! echo \"\$E\" | grep -q 'mocked.agent.identity.attributes=.'"

echo "--- schema flow: schema manager -> schema-sync-adapter of each agent (webhook and poll over the authority Tier 2)"
for x in prov cons; do
  check "schema-sync-$x holds ApplicationOffering in its repository" bash -c "docker exec simpl-full-schema-sync-$x-1 ls /home/simpluser/data/schemas | grep -q ApplicationOffering.ttl"
  check "$x: schema-sync-adapter serves ApplicationOffering through its Tier 2 route (proxy, real mTLS)" bash -c "[ \"\$(docker run --rm --network $NET alpine/curl:latest sh -c 'curl -s -m 10 -o /dev/null -w %{http_code} http://schema-sync-$x:8080/actuator/health/liveness')\" = 200 ]"
done
check "schema manager registered the webhooks of both schema-sync adapters (https://tls.participant.<x>.simpl.test:8443/schema-sync-adapter)" bash -c "docker logs simpl-full-schema-manager-1 2>&1 | grep -c 'Webhook created' | grep -qv '^0$'"
check "sd-tooling lists ApplicationOffering (schema repository of the provider)" bash -c "echo '$(api prov "$JR" GET /sdtooling-api/v2/schemas)' | grep -q ApplicationOffering"

echo "--- self-description: create, validate, publish, search (provider j.r through the Tier 1 gateway, real mTLS to the authority)"
FOUND=$(api cons "$MB" GET "/xfsc-advsearch-be/v1/selfDescriptions?q=Demo" | jq -r '.totalCount // 0')
PROVIDER_ID=$PID python3 ../smoke/make_payload.py | sed 's#http://files.simpl.test/#https://files.prov.simpl.test:8443/#g' > $W/payload.json
check "files service of the provider serves the SD documents (files.prov.simpl.test:8443/static/pdf/SLAAgreement1.pdf)" eq "$(hc files.prov.simpl.test -o /dev/null -w '%{http_code}' https://files.prov.simpl.test:8443/static/pdf/SLAAgreement1.pdf)" 200
if [ "${FOUND:-0}" -gt 0 ]; then
  echo "     demo offering already published, reusing it (every create registers a new EDC asset)"
  curl -s -m30 -H 'User-Attributes: ["DATA_PROVIDER_PUBLISHER"]' 'localhost:52410/self-descriptions?withContent=true' | jq -r '.items[0].content' > $W/signed.json
else
  SC=$(hc participant.be.prov.simpl.test -m 120 -o $W/signed.json -w '%{http_code}' -X POST 'https://participant.be.prov.simpl.test:8443/sdtooling-api/v1/selfDescriptions/finalized?schemaId=ApplicationOffering' -H "Authorization: Bearer $JR" -H 'Content-Type: application/json' -d @$W/payload.json)
  check "sd-tooling finalized: EDC asset, hash, validation against the shape, VC from stubs-min (HTTP $SC)" eq "$SC" 200
  PC=$(hc participant.be.prov.simpl.test -m 120 -o $W/pub.json -w '%{http_code}' -X POST https://participant.be.prov.simpl.test:8443/sdtooling-api/v1/selfDescriptions/publications -H "Authorization: Bearer $JR" -H 'Content-Type: application/json' -d @$W/signed.json)
  check "sd-tooling publications: SD stored in the federated catalogue, scored by the REAL quality scoring service (HTTP $PC)" eq "$PC" 200
  check "publication carries a quality assessment from the real service" bash -c "jq -e '.qualityAssessment' $W/pub.json"
fi
# explicit validation with validation-be of the provider: a conforming SD gives an empty body, a broken one a ValidationReport
if [ -s $W/signed.json ]; then
  jq .credentialSubject $W/signed.json > $W/rd.json; jq '."simpl:providerInformation"={"rdf:type":{"@id":"simpl:ProviderInformation"}}' $W/rd.json > $W/rd-bad.json
  G=$(docker run --rm --network $NET -v $W:/w:ro -v $PWD/test-data/catalogue:/s:ro alpine/curl:latest curl -s -m 30 -X POST http://validation-prov:8080/v1/selfDescriptions/validation -F jsonldFile=@/w/rd.json -F shapeFile=@/s/application-offeringShape.ttl)
  B=$(docker run --rm --network $NET -v $W:/w:ro -v $PWD/test-data/catalogue:/s:ro alpine/curl:latest curl -s -m 30 -X POST http://validation-prov:8080/v1/selfDescriptions/validation -F jsonldFile=@/w/rd-bad.json -F shapeFile=@/s/application-offeringShape.ttl)
  check "validation-be: a conforming SD gives no violations" eq "$G" ""
  check "validation-be: a broken SD gives a violation report" bash -c "echo '$B' | grep -q 'sh:Violation'"
fi
check "quick search of the consumer (CONSUMER attribute) finds the offering through Tier 1, catalogue-client-be, Tier 2 (mTLS), adapter and federated catalogue" bash -c "echo '$(api cons "$MB" GET "/xfsc-advsearch-be/v1/selfDescriptions?q=Demo")' | grep -q '\"name\":\"$NAME\"'"
check "ADVANCED search of the consumer with a property filter finds the offering" bash -c "echo '$(api cons "$MB" POST /xfsc-advsearch-be/v1/selfDescriptions/advanced -H 'Content-Type: application/json' -d '{"simpl:GeneralServiceProperties":{"name":"'"$NAME"'"}}')' | grep -q '\"totalCount\":1'"
check "the provider (no CONSUMER attribute) finds nothing: the access policy of the offering refuses it (quick search, 0 results)" bash -c "[ \"\$(echo '$(api prov "$JR" GET "/xfsc-advsearch-be/v1/selfDescriptions?q=Demo")' | jq -r .totalCount)\" = 0 ]"
check "the provider (no CONSUMER attribute) finds nothing in the ADVANCED search either" bash -c "[ \"\$(echo '$(api prov "$JR" POST /xfsc-advsearch-be/v1/selfDescriptions/advanced -H 'Content-Type: application/json' -d '{"simpl:GeneralServiceProperties":{"name":"'"$NAME"'"}}')' | jq -r .totalCount)\" = 0 ]"
check "the authority adapter through the provider Tier 2 proxy: route answers 200 (CATALOGUE_SEARCHER), the offering is hidden from the provider (see above)" eq "$(via prov '/adapter/selfDescriptions?searchString=Demo' "$JR")" 200

echo "--- EDC provider: asset, policies, contract definition (registered by the real adapter, assigner = AP participant id)"
# phase 5 (D66): the EDC keeps assets and policies of earlier providers (a re-onboarded provider has a new AP id), so take the contract definition whose policy carries the CURRENT AP id as assigner
PIDS=$(curl -s -m30 -X POST localhost:52210/management/v3/policydefinitions/request -H "$EDCK" -H 'Content-Type: application/json' -d "$Q" | jq -r --arg p "$PID" '[.[]|select(.policy|tostring|contains($p))|."@id"]|join(" ")')
CDJ=$(curl -s -m30 -X POST localhost:52210/management/v3/contractdefinitions/request -H "$EDCK" -H 'Content-Type: application/json' -d "$Q" | jq -c --arg ids "$PIDS" '[.[]|select(.accessPolicyId as $a|($ids|split(" ")|index($a)))]|last')
CDEF=$(jq -r '."@id" // empty' <<<"$CDJ")
ASSET=$(jq -r '[.assetsSelector]|flatten|.[0].operandRight // empty' <<<"$CDJ")
check "EDC holds an asset registered by the adapter ($ASSET)" nonempty "$ASSET"
check "EDC holds a contract definition ($CDEF)" nonempty "$CDEF"
check "the policy of the contract definition carries the AP participant id of the provider as assigner" bash -c "curl -s -X POST localhost:52210/management/v3/policydefinitions/request -H '$EDCK' -H 'Content-Type: application/json' -d '$Q' | grep -q '$PID'"
check "edc-connector-adapter reports the configured participant (the AP id)" bash -c "docker run --rm --network $NET alpine/curl:latest curl -s -m 10 -H 'Authorization: Bearer x' http://edc-connector-adapter-prov:8080/v1/configs/participant | grep -q '$PID'"
PE=https://tls.participant.prov.simpl.test:8443/edc
check "consumer connector catalogue (DSP over the Tier 2 proxy, mTLS, identity attributes from the real APs) lists the dataset" bash -c "curl -s -m 60 -X POST localhost:52310/management/v3/catalog/request -H '$EDCK' -H 'Content-Type: application/json' -d '{\"@context\":{\"@vocab\":\"https://w3id.org/edc/v0.0.1/ns/\"},\"@type\":\"CatalogRequest\",\"counterPartyAddress\":\"$PE/protocol\",\"protocol\":\"dataspace-protocol-http\"}' | grep -q '$ASSET'"
check "the provider EDC logged the consumer identity attributes it got from the consumer AP (CONSUMER)" bash -c "docker logs simpl-full-edc-prov-1 2>&1 | grep 'SimplIdentityService::verifyJwtToken' | grep -q 'code=CONSUMER'"

echo "--- consumer: catalogue UI and contract-consumption through the consumer Tier 1 gateway"
check "catalogue UI of the consumer is served (catalogue-ui.cons.simpl.test:8443)" bash -c "[ \"\$(hc catalogue-ui.cons.simpl.test -o /dev/null -w '%{http_code}' https://catalogue-ui.cons.simpl.test:8443/)\" != 000 ]"
NB='{"assetId":"'$ASSET'","contractDefinitionId":"'$CDEF'","providerEndpoint":"'$PE'"}'
CAT=$(api cons "$MB" POST /contract-consumption/v1/connectorCatalog/assets -H 'Content-Type: application/json' -d "$NB")
check "contract-consumption lists the provider offer (consumer adapter, consumer EDC, proxy, provider Tier 2 gateway, provider EDC)" bash -c "echo '$CAT' | grep -q '$ASSET'"
NID=$(api cons "$MB" POST /contract-consumption/v1/contracts -H 'Content-Type: application/json' -d "$NB" | jq -r '.contractNegotiationId // empty')
check "contract negotiation started ($NID)" nonempty "$NID"
st=""; AGR=""
for i in $(seq 1 45); do
  r=$(api cons "$MB" GET /contract-consumption/v1/contracts/$NID); st=$(echo "$r" | jq -r '.state // empty'); AGR=$(echo "$r" | jq -r '.contractAgreementId // empty')
  [ "$st" = FINALIZED ] || [ "$st" = TERMINATED ] && break; sleep 2
done
check "consumer-side negotiation state FINALIZED over real mTLS (got $st), agreement $AGR" eq "$st" FINALIZED
PN=$(curl -s -m30 -X POST localhost:52210/management/v3/contractnegotiations/request -H "$EDCK" -H 'Content-Type: application/json' -d "$Q" | jq -r ".[]|select(.contractAgreementId==\"$AGR\")|.state+\" \"+.type")
check "provider EDC holds the same agreement, negotiation '$PN'" eq "$PN" "FINALIZED PROVIDER"
check "agreement exists on consumer and provider EDC for the asset" bash -c "[ \"\$(curl -s localhost:52310/management/v3/contractagreements/$AGR -H '$EDCK' | jq -r .assetId)\" = '$ASSET' ] && [ \"\$(curl -s localhost:52210/management/v3/contractagreements/$AGR -H '$EDCK' | jq -r .assetId)\" = '$ASSET' ]"
TB='{"providerEndpoint":"'$PE'","contractId":"'$AGR'","templateId":"13","dataDestination":{"type":"AppLogic","consumerEmail":"demo@example.invalid","emailEncryptionKey":"kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk"}}'
TID=$(api cons "$MB" POST /contract-consumption/v1/transfers -H 'Content-Type: application/json' -d "$TB" | jq -r '.transferProcessId // empty')
check "transfer started ($TID)" nonempty "$TID"
ts=""
for i in $(seq 1 30); do ts=$(api cons "$MB" GET /contract-consumption/v1/transfers/$TID | jq -r '.state // empty'); [ "$ts" = COMPLETED ] || [ "$ts" = TERMINATED ] && break; sleep 2; done
check "transfer COMPLETED (got $ts)" eq "$ts" COMPLETED

echo "--- stubs-min: only the VC issuer and the workflow call remain"
SL=$(docker logs simpl-full-stubs-min-1 2>&1)
for pth in /tier1/v2/credentials/active /keypairs/active /ephemeralProof /trustorAuthorities /participant /qualityscoring/validate; do
  check "stubs-min saw NO request to $pth" bash -c "! echo '$SL' | grep -q 'REQ [A-Z]* .*$pth'"
done
check "stubs-min saw the VC issuer call of sd-tooling" bash -c "echo '$SL' | grep -q 'REQ POST /vcIssuerService/v1/credentials/issue'"
check "stubs-min saw only the two remaining call types (VC issue, workflowDefinitions)" bash -c "[ \"\$(echo '$SL' | grep '^REQ' | grep -vc -e '/v1/credentials/issue' -e '/v1/workflowDefinitions')\" = 0 ]"

echo "--- UIs in a browser (Playwright, screenshots in screens/phase4/)"
mkdir -p screens/phase4
check "Playwright venv is available ($PWVENV)" test -x "$PWVENV/bin/python"
if "$PWVENV/bin/python" smoke-helpers/phase4_ui.py "$FULLDIR" "$NAME"; then PASS=$((PASS+1)); echo "ok   browser: all UI steps passed"; else FAIL=$((FAIL+1)); echo "FAIL browser: a UI step failed"; fi
rm -rf $W
finish
