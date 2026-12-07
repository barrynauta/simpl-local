#!/bin/bash
# Smoke test, phase 1 (authority catalogue chain), phase 2a (provider side) and phase 2b (consumer side). Run from anywhere: bash smoke/smoke.sh
D="$(cd "$(dirname "$0")" && pwd)"
[ -f "$D/../.env" ] && { set -a; . "$D/../.env"; set +a; }
UA='User-Attributes: ["DATA_PROVIDER_PUBLISHER"]'
SEARCHER='User-Attributes: ["CONSUMER"]'   # the demo offering's access policy is for assignee CONSUMER
EDC='X-Api-Key: password'
ok(){ [ "$1" = "$2" ] && echo "PASS $3" || { echo "FAIL $3 (got $1, want $2)"; FAILED=1; }; }
yes(){ if [ "$1" = 1 ]; then echo "PASS $2"; else echo "FAIL $2"; FAILED=1; fi; }
c(){ curl -s -m60 -o /dev/null -w '%{http_code}' "$@"; }
FAILED=0
if [ -f "$D/../.env" ] && [ "${1:-}" != story ]; then echo "INFO .env present: a phase 3 story has switched the identity of the EDCs and its provider is off-boarded, so the phase 2b negotiation checks below are expected to fail. Run demo/clean-start.sh for a clean baseline."; fi
echo "--- waiting for the stack (schema file synced, ontology loaded, adapters up), at most 4 minutes"
for i in $(seq 1 48); do
  docker exec simpl-real-schema-sync-provider-1 ls /home/simpluser/data/schemas 2>/dev/null | grep -q 'ApplicationOffering.ttl' \
   && curl -s -H "$UA" localhost:38081/schemas | grep -q 'gaia-x/simpl#' \
   && curl -sf -o /dev/null localhost:38086/actuator/health/liveness && curl -sf -o /dev/null localhost:48086/actuator/health/liveness \
   && curl -sf -o /dev/null localhost:48089/actuator/health/liveness && curl -sf -o /dev/null localhost:38082/actuator/health/liveness && break
  sleep 5
done
echo "--- phase 1: authority chain"
ok "$(c localhost:38081/health)" 200 "federated catalogue health"
ok "$(c localhost:38084/health)" 200 "catalogue adapter health"
ok "$(c localhost:38085/health)" 200 "schema manager health"
ok "$(c localhost:33030/\$/ping)" 200 "fuseki ping"
# Schema name must be PascalCase and unique; re-runs get 409 (already exists), also fine.
r=$(c -X POST localhost:38085/schemas -F schemaFile=@$D/application-offeringShape.ttl -F name=ApplicationOffering -F title="Application offering" -F description="Demo shape" -F resourceType=Application)
case $r in 201|409) echo "PASS schema manager accepts schema ($r)";; *) echo "FAIL schema create ($r)"; FAILED=1;; esac
curl -s localhost:38085/schemas | grep -q ApplicationOffering && echo "PASS schema manager lists it" || { echo "FAIL schema list"; FAILED=1; }
if docker ps --format '{{.Names}}' | grep -q '^simpl-real-neo4j-1$'; then   # the Cypher /query endpoint is the only thing here that needs Neo4j
  ok "$(c -X POST localhost:38081/query -H 'Content-Type: application/json' -H "$UA" -d '{"statement":"MATCH (n) RETURN count(n) AS c","parameters":{}}')" 200 "federated catalogue Cypher query with User-Attributes (needs Neo4j)"
else echo "INFO neo4j off: federated catalogue /query (Cypher) skipped, expected 500 without a graph store"; fi
ok "$(c -H "$UA" 'localhost:38084/selfDescriptions?searchString=x')" 200 "adapter forwards quick search to catalogue"
ok "$(c -X POST localhost:38084/selfDescriptions/advancedSearch -H 'Content-Type: application/json' -H "$UA" -d '{}')" 200 "adapter forwards advanced search"

echo "--- phase 2a: provider side"
ok "$(c localhost:38090/health)" 200 "stubs (quality scoring, auth provider, vc issuer) health"
ok "$(c localhost:38086/actuator/health/liveness)" 200 "edc-connector-adapter (provider) liveness"
ok "$(c localhost:38082/actuator/health/liveness)" 200 "sd-tooling liveness"
ok "$(c localhost:38083/actuator/health/liveness)" 200 "validation liveness"
ok "$(c localhost:38087/actuator/health/liveness)" 200 "schema-sync-adapter (provider) liveness"
ok "$(c localhost:38088/status)" 200 "simpl-files"
ok "$(c -X POST localhost:39193/management/v3/assets/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}')" 200 "EDC provider management API (api key)"
if docker ps --format '{{.Names}}' | grep -q '^simpl-real-neo4j-1$'; then
  n=$(docker exec simpl-real-neo4j-1 cypher-shell -u neo4j -p neo12345 --format plain "CALL n10s.graphconfig.show() YIELD param RETURN count(param)" 2>/dev/null | tail -1)
  [ "${n:-0}" -gt 0 ] 2>/dev/null && echo "PASS n10s graph config initialised ($n params)" || { echo "FAIL n10s graph config missing"; FAILED=1; }
else echo "INFO neo4j not running (profile neo4j off), graph checks skipped"; fi
curl -s -H "$UA" localhost:38081/schemas | grep -q 'gaia-x/simpl#' && echo "PASS federated catalogue holds the SIMPL ontology" || { echo "FAIL SIMPL ontology missing in federated catalogue"; FAILED=1; }

echo "--- schema flow: schema manager -> schema-sync-adapter (provider)"
ok "$(c localhost:38087/v1/schemas/ApplicationOffering/1 -H 'Authorization: Bearer x')" 200 "schema-sync-adapter serves ApplicationOffering v1 (synced from schema manager)"
docker exec simpl-real-schema-sync-provider-1 ls /home/simpluser/data/schemas 2>/dev/null | grep -q 'ApplicationOffering.ttl' && echo "PASS schema file present in the provider schema repository volume" || { echo "FAIL schema file not in volume"; FAILED=1; }
curl -s -H 'Authorization: Bearer x' localhost:38082/v2/schemas | grep -q ApplicationOffering && echo "PASS sd-tooling lists ApplicationOffering" || { echo "FAIL sd-tooling schema list"; FAILED=1; }

echo "--- self-description: create, validate, publish, search"
JWT=$(python3 -c "
import base64,json
b=lambda o: base64.urlsafe_b64encode(json.dumps(o).encode()).rstrip(b'=').decode()
print(b({'alg':'none','typ':'JWT'})+'.'+b({'sub':'demo','identity_attributes':['DATA_PROVIDER_PUBLISHER']})+'.x')")
AUTH="Authorization: Bearer $JWT"
found=$(curl -s -m60 -H "$SEARCHER" 'localhost:38084/selfDescriptions?searchString=Demo%20application%20offering' | python3 -c "import sys,json;print(json.load(sys.stdin).get('totalCount',0))" 2>/dev/null)
python3 "$D/make_payload.py" > /tmp/simpl-real-sdpayload.json
if [ "${found:-0}" -gt 0 ]; then
  echo "INFO demo offering already published, skipping create (every create registers a new EDC asset)"
  curl -s -m30 -H "$UA" 'localhost:38081/self-descriptions?withContent=true' | python3 -c "import sys,json;open('/tmp/simpl-real-signed.json','w').write(json.load(sys.stdin)['items'][0]['content'])"
else
  r=$(curl -s -m120 -o /tmp/simpl-real-signed.json -w '%{http_code}' -X POST "localhost:38082/v1/selfDescriptions/finalized?schemaId=ApplicationOffering" -H "$AUTH" -H 'Content-Type: application/json' -d @/tmp/simpl-real-sdpayload.json)
  ok "$r" 200 "sd-tooling finalized: EDC registration, hash, validation against the shape, stub signature"
  r=$(curl -s -m120 -o /tmp/simpl-real-pub.json -w '%{http_code}' -X POST localhost:38082/v1/selfDescriptions/publications -H "$AUTH" -H 'Content-Type: application/json' -d @/tmp/simpl-real-signed.json)
  ok "$r" 200 "sd-tooling publications: SD stored in the federated catalogue (quality scoring stub answered)"
fi
# explicit validation with validation-be: a conforming SD gives an empty body, a broken one a ValidationReport
python3 - <<'PY'
import json,subprocess,os
p='/tmp/simpl-real-signed.json'
if os.path.exists(p):
    d=json.load(open(p))['credentialSubject']; json.dump(d,open('/tmp/simpl-real-rd.json','w'))
    b=dict(d); b['simpl:providerInformation']={'rdf:type':{'@id':'simpl:ProviderInformation'}}; json.dump(b,open('/tmp/simpl-real-rd-bad.json','w'))
PY
if [ -f /tmp/simpl-real-rd.json ]; then
  g=$(curl -s -m30 -X POST localhost:38083/v1/selfDescriptions/validation -F jsonldFile=@/tmp/simpl-real-rd.json -F shapeFile=@$D/application-offeringShape.ttl)
  b=$(curl -s -m30 -X POST localhost:38083/v1/selfDescriptions/validation -F jsonldFile=@/tmp/simpl-real-rd-bad.json -F shapeFile=@$D/application-offeringShape.ttl)
  [ -z "$g" ] && echo "PASS validation-be: conforming SD gives no violations" || { echo "FAIL validation-be on conforming SD"; FAILED=1; }
  echo "$b" | grep -q 'sh:Violation' && echo "PASS validation-be: broken SD gives a violation report" || { echo "FAIL validation-be on broken SD"; FAILED=1; }
fi
q=$(curl -s -m60 -H "$SEARCHER" 'localhost:38084/selfDescriptions?searchString=Demo%20application%20offering')
echo "$q" | grep -q '"name":"Demo application offering"' && echo "PASS catalogue adapter quick search finds the published offering (identity attribute CONSUMER)" || { echo "FAIL quick search does not find it: $q"; FAILED=1; }
q0=$(curl -s -m60 -H "$UA" 'localhost:38084/selfDescriptions?searchString=Demo%20application%20offering')
echo "$q0" | grep -q '"totalCount":0' && echo "PASS same search with only DATA_PROVIDER_PUBLISHER finds nothing (access policy is enforced)" || { echo "FAIL access policy not enforced"; FAILED=1; }
echo "$(curl -s -m60 -X POST localhost:38084/selfDescriptions/advancedSearch -H 'Content-Type: application/json' -H "$SEARCHER" -d '{}')" | grep -q 'Demo application offering' && echo "PASS advanced search (empty filter) lists it" || { echo "FAIL advanced search"; FAILED=1; }

echo "--- EDC provider: asset, policies, contract definition, catalogue offer"
ASSET=$(curl -s -m30 -X POST localhost:39193/management/v3/assets/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}' | python3 -c "import sys,json;a=json.load(sys.stdin);print(a[-1]['@id'] if a else '')")
[ -n "$ASSET" ] && echo "PASS EDC holds an asset registered by the adapter ($ASSET)" || { echo "FAIL no EDC asset"; FAILED=1; }
n=$(curl -s -m30 -X POST localhost:39193/management/v3/contractdefinitions/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}' | python3 -c "import sys,json;print(len(json.load(sys.stdin)))")
[ "${n:-0}" -gt 0 ] && echo "PASS EDC holds $n contract definition(s)" || { echo "FAIL no contract definition"; FAILED=1; }
ok "$(c localhost:38086/v1/configs/participant -H 'Authorization: Bearer x')" 200 "edc-connector-adapter reports the configured participant"
cat=$(curl -s -m60 -X POST localhost:39193/management/v3/catalog/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"CatalogRequest","counterPartyAddress":"http://edc-provider:19194/protocol","protocol":"dataspace-protocol-http"}')
echo "$cat" | grep -q 'odrl:Offer' && echo "PASS EDC catalogue (DSP catalog request against its own protocol endpoint) lists an offer" || { echo "FAIL EDC catalogue has no offer"; FAILED=1; }
echo "$cat" | grep -q "$ASSET" && echo "PASS the offer's dataset id is the asset id" || { echo "FAIL asset not in catalogue"; FAILED=1; }

echo "--- phase 2b: consumer side (router :38100 stands in for tier1-gateway and adds identity attribute + bearer)"
R=localhost:38100
ok "$(c localhost:48086/actuator/health/liveness)" 200 "edc-connector-adapter (consumer) liveness"
ok "$(c localhost:48089/actuator/health/liveness)" 200 "contract-consumption liveness"
ok "$(c localhost:48090/actuator/health/liveness)" 200 "catalogue-client-be liveness"
ok "$(c -X POST localhost:49193/management/v3/assets/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}')" 200 "EDC consumer management API"
ok "$(c $R/)" 200 "catalogue UI served through the router"
# (a) consumer searches through catalogue-client-be
q=$(curl -s -m60 "$R/api/search/v1/selfDescriptions?q=Demo")
echo "$q" | grep -q '"name":"Demo application offering"' && echo "PASS (a) catalogue-client-be quick search through the router finds the offering" || { echo "FAIL (a) quick search: $q"; FAILED=1; }
q=$(curl -s -m60 -X POST "$R/api/search/v1/selfDescriptions/advanced" -H 'Content-Type: application/json' -d '{"simpl:GeneralServiceProperties":{"name":"Demo application offering"}}')
echo "$q" | grep -q '"totalCount":1' && echo "PASS (a) catalogue-client-be ADVANCED search with a property filter finds the offering" || { echo "FAIL (a) advanced search: $q"; FAILED=1; }
# (b) UI in a browser
PW=/private/tmp/pwvenv/bin/python
if [ -x "$PW" ]; then
  $PW "$D/ui_search.py" "$D/ui-search.png" | grep -q UI_OK && echo "PASS (b) catalogue UI in a browser: quick search shows the offering, screenshot smoke/ui-search.png" || { echo "FAIL (b) UI search"; FAILED=1; }
else echo "INFO (b) skipped: no Playwright venv at $PW"; fi
# (c) negotiation through contract-consumption -> edc-connector-adapter (consumer) -> consumer EDC -> provider EDC
ASSET=$(curl -s -m30 -X POST localhost:39193/management/v3/assets/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}' | python3 -c "import sys,json;a=json.load(sys.stdin);print(a[-1]['@id'] if a else '')")
CDEF=$(curl -s -m30 -X POST localhost:39193/management/v3/contractdefinitions/request -H "$EDC" -H 'Content-Type: application/json' -d '{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}' | python3 -c "import sys,json;a=json.load(sys.stdin);print(a[-1]['@id'] if a else '')")
NB='{"assetId":"'$ASSET'","contractDefinitionId":"'$CDEF'","providerEndpoint":"http://edc-provider:19194"}'
cat=$(curl -s -m60 -X POST "$R/api/consumption/v1/connectorCatalog/assets" -H 'Content-Type: application/json' -d "$NB")
echo "$cat" | grep -q "$ASSET" && echo "PASS (c) contract-consumption lists the provider's offer through consumer adapter and consumer EDC (DSP catalog request)" || { echo "FAIL (c) catalog: $cat"; FAILED=1; }
NID=$(curl -s -m60 -X POST "$R/api/consumption/v1/contracts" -H 'Content-Type: application/json' -d "$NB" | python3 -c "import sys,json;print(json.load(sys.stdin).get('contractNegotiationId',''))" 2>/dev/null)
[ -n "$NID" ] && echo "INFO negotiation id (consumer side) $NID" || { echo "FAIL (c) no negotiation id"; FAILED=1; }
st=""; AGR=""
for i in $(seq 1 30); do
  r=$(curl -s -m20 "$R/api/consumption/v1/contracts/$NID")
  st=$(echo "$r" | python3 -c "import sys,json;print(json.load(sys.stdin).get('state',''))" 2>/dev/null)
  AGR=$(echo "$r" | python3 -c "import sys,json;print(json.load(sys.stdin).get('contractAgreementId') or '')" 2>/dev/null)
  [ "$st" = FINALIZED ] || [ "$st" = TERMINATED ] && break; sleep 2
done
[ "$st" = FINALIZED ] && echo "PASS (c) consumer-side negotiation state FINALIZED, agreement $AGR" || { echo "FAIL (c) consumer negotiation state '$st'"; FAILED=1; }
NQ='{"@context":{"@vocab":"https://w3id.org/edc/v0.0.1/ns/"},"@type":"QuerySpec"}'
pn=$(curl -s -m30 -X POST localhost:39193/management/v3/contractnegotiations/request -H "$EDC" -H 'Content-Type: application/json' -d "$NQ" | python3 -c "
import sys,json
for a in json.load(sys.stdin):
    if a.get('contractAgreementId')=='$AGR': print(a['@id']+' '+a['state']+' '+a['type'])")
echo "$pn" | grep -q 'FINALIZED PROVIDER' && echo "PASS (c) provider EDC holds the same agreement, negotiation $pn" || { echo "FAIL (c) provider side: '$pn'"; FAILED=1; }
ag=$(curl -s -m30 localhost:49193/management/v3/contractagreements/$AGR -H "$EDC" | python3 -c "import sys,json;a=json.load(sys.stdin);print(a.get('@id',''),a.get('assetId',''))")
ag2=$(curl -s -m30 localhost:39193/management/v3/contractagreements/$AGR -H "$EDC" | python3 -c "import sys,json;a=json.load(sys.stdin);print(a.get('@id',''),a.get('assetId',''))")
[ "$ag" = "$AGR $ASSET" ] && [ "$ag2" = "$AGR $ASSET" ] && echo "PASS (c) agreement $AGR exists on consumer and provider EDC for asset $ASSET" || { echo "FAIL (c) agreement lookup: '$ag' '$ag2'"; FAILED=1; }
# transfer (AppLogic-PUSH, the type of the demo offering, template 13)
KEY=$(python3 -c "print('k'*32)")
TID=$(curl -s -m90 -X POST "$R/api/consumption/v1/transfers" -H 'Content-Type: application/json' -d '{"providerEndpoint":"http://edc-provider:19194","contractId":"'$AGR'","templateId":"13","dataDestination":{"type":"AppLogic","consumerEmail":"demo@example.invalid","emailEncryptionKey":"'$KEY'"}}' | python3 -c "import sys,json;print(json.load(sys.stdin).get('transferProcessId',''))" 2>/dev/null)
[ -n "$TID" ] && echo "INFO transfer process id $TID" || { echo "FAIL (c) transfer did not start"; FAILED=1; }
ts=""
for i in $(seq 1 20); do
  ts=$(curl -s -m20 "$R/api/consumption/v1/transfers/$TID" | python3 -c "import sys,json;print(json.load(sys.stdin).get('state',''))" 2>/dev/null)
  [ "$ts" = COMPLETED ] || [ "$ts" = TERMINATED ] && break; sleep 2
done
[ "$ts" = COMPLETED ] && echo "PASS (c) transfer COMPLETED (consumer transfer $TID)" || { echo "FAIL (c) transfer state '$ts'"; FAILED=1; }
if [ "${1:-}" = story ]; then
  echo "--- phase 3: participant story (onboarding build, real stack, off-boarding build), see demo/run-story.py"
  python3 -I "$D/../demo/run-story.py" > "$D/../demo/last-story.txt" 2>&1; sr=$?
  grep -E '^(PASS|FAIL|FINDING|[0-9]+ checks|STORY|memory)' "$D/../demo/last-story.txt" | cut -c1-220
  [ $sr = 0 ] && echo "PASS phase 3 story: onboarding, real stack, off-boarding (STOPPED then COMPLETED), effect tests recorded" || { echo "FAIL phase 3 story"; FAILED=1; }
fi
echo "RESULT negotiation=$NID agreement=$AGR consumerNegState=$st providerNeg=$pn transfer=$TID transferState=$ts"
[ "$FAILED" = 0 ] && echo "ALL CHECKS PASSED" || echo "SOME CHECKS FAILED"
exit $FAILED
