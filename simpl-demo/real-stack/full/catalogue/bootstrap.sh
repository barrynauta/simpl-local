#!/bin/sh
# One-shot, idempotent. Stands in for the authority's own post install job (authority-cc-chart v1.2.7 charts/templates/import-ttl.yaml, which loads the
# SIMPL ontology and the merged shapes into the federated catalogue from a public GitLab URL) and for an authority user uploading the demo shape in the
# Schema Manager UI. Same files as simpl-real (../smoke/*.ttl). Direct calls inside the compose network, no token (the authority services do not check one).
set -u
UA='User-Attributes: ["DATA_PROVIDER_PUBLISHER"]'
FC=http://xsfc-service:8081
SM=http://schema-manager-service:8085
wait_for() { for i in $(seq 1 90); do curl -sf -o /dev/null "$1" && return 0; sleep 3; done; echo "timeout waiting for $1"; return 1; }
wait_for $FC/health || exit 1
wait_for $SM/health || exit 1
code=$(curl -s -o /dev/null -w '%{http_code}' -X POST $SM/schemas -F schemaFile=@/data/application-offeringShape.ttl \
  -F name=ApplicationOffering -F title="Application offering" -F description="Demo shape" -F resourceType=Application)
echo "schema manager: ApplicationOffering -> $code"
if curl -s -H "$UA" $FC/schemas | grep -q 'gaia-x/simpl#'; then
  echo "federated catalogue: SIMPL ontology already loaded"
else
  code=$(curl -s -o /dev/null -w '%{http_code}' -X POST $FC/schemas -H "$UA" -H 'Content-Type: text/turtle' --data-binary @/data/simpl_ontology.ttl)
  echo "federated catalogue: SIMPL ontology -> $code"
fi
