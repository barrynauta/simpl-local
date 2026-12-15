#!/bin/bash
# Prepares a freshly started full stack (up.sh) for demo/record_full.py: what DATA-OFFERING-TEST.md did by hand on 11 Dec 2026.
#   Garage layout, buckets, test key and sample file; the connectors recreated with the Garage settings; the DataOffering schema in the
#   authority schema manager (shape from resource-description-schemas sdtooling-sd-schemas-utils, main 8660b72, copied to full/catalogue/shapes/).
# Idempotent. About 1 to 2 minutes.
set -euo pipefail
cd "$(dirname "$0")/../full"
grep -q docker-compose.garage.yml .env || { echo "add docker-compose.garage.yml to COMPOSE_FILE in .env first"; exit 1; }
docker compose up -d garage >/dev/null && bash garage/setup.sh
docker compose up -d --no-deps --force-recreate edc-prov edc-cons >/dev/null && docker compose restart tier2-gateway-prov tier2-gateway-cons >/dev/null
NET=$(docker inspect simpl-full-postgres-1 --format '{{range $k,$v := .NetworkSettings.Networks}}{{$k}} {{end}}' | awk '{print $1}')
if docker run --rm --network "$NET" curlimages/curl -s http://schema-manager-service:8085/schemas | grep -q '"DataOffering"'; then
  echo "schema manager: DataOffering already registered"
else
  code=$(docker run --rm --network "$NET" -v "$PWD/catalogue/shapes:/s:ro" curlimages/curl -s -o /dev/null -w '%{http_code}' -X POST http://schema-manager-service:8085/schemas \
    -F schemaFile=@/s/data-offeringShape.ttl -F name=DataOffering -F title="Data offering" -F description="Data offering shape" -F resourceType=Data)
  echo "schema manager: DataOffering -> $code"; [ "$code" = 201 ] || [ "$code" = 200 ] || exit 1
fi
for i in $(seq 1 60); do docker exec simpl-full-schema-sync-prov-1 test -f /home/simpluser/data/schemas/DataOffering.json && break; sleep 2; done   # the provider needs the schema before finalized works
docker compose ps edc-prov edc-cons --format '{{.Name}} {{.Status}}'
echo "prep-recording: ready"
