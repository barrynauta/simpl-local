#!/bin/sh
# One-shot bootstrap, idempotent. Replaces what the authority onboarding normally does.
# 1. publish the demo shape to the schema manager (409 = already there)
# 2. load the SIMPL ontology into the federated catalogue (it refuses every SD without it)
set -u
UA='User-Attributes: ["DATA_PROVIDER_PUBLISHER"]'
wait_for() { for i in $(seq 1 60); do curl -sf -o /dev/null "$1" && return 0; sleep 3; done; echo "timeout waiting for $1"; return 1; }
wait_for http://federated-catalogue:8081/health || exit 1
wait_for http://schema-manager:8085/health || exit 1
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST http://schema-manager:8085/schemas -F schemaFile=@/smoke/application-offeringShape.ttl \
  -F name=ApplicationOffering -F title="Application offering" -F description="Demo shape" -F resourceType=Application)
echo "schema manager: ApplicationOffering -> $code"
if curl -s -H "$UA" http://federated-catalogue:8081/schemas | grep -q 'gaia-x/simpl#'; then
  echo "federated catalogue: SIMPL ontology already loaded"
else
  code=$(curl -s -o /dev/null -w '%{http_code}' -X POST http://federated-catalogue:8081/schemas -H "$UA" -H 'Content-Type: text/turtle' --data-binary @/smoke/simpl_ontology.ttl)
  echo "federated catalogue: SIMPL ontology -> $code"
fi
