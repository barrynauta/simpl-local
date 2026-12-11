#!/usr/bin/env bash
# Data Offering end to end on Garage (DATA-OFFERING-TEST.md): publish through the provider SD tooling, consumer search, negotiation, transfer
# into consumer-bucket, content check, then revoke (the off-boarding checks count active offerings stack-wide). Needs docker-compose.garage.yml
# in COMPOSE_FILE, garage/setup.sh done, and the DataOffering schema registered in the schema manager.
set -euo pipefail
cd "$(dirname "$0")/.."
T=$(mktemp -d); trap 'rm -rf $T' EXIT
hp() { curl -sS -m 180 --resolve participant.be.prov.simpl.test:8443:127.0.0.1 --cacert certs/ca.crt "$@"; }
hc() { curl -sS -m 90 --resolve participant.be.cons.simpl.test:8443:127.0.0.1 --cacert certs/ca.crt "$@"; }
tok() { $1 -d client_id=frontend-cli -d username=$2 -d password=password -d grant_type=password https://participant.be.$3.simpl.test:8443/auth/realms/participant/protocol/openid-connect/token | jq -r .access_token; }
APP_PAYLOAD_PY=../smoke/make_payload.py PROVIDER_ID=$(jq -r .participantId state/agents/prov.json) python3 catalogue/make_data_payload.py > $T/payload.json
JR=$(tok hp j.r prov); B=https://participant.be.prov.simpl.test:8443/sdtooling-api
[ "$(hp -o $T/signed.json -w '%{http_code}' -X POST "$B/v1/selfDescriptions/finalized?schemaId=DataOffering" -H "Authorization: Bearer $JR" -H 'Content-Type: application/json' -d @$T/payload.json)" = 200 ] || { echo "FAIL finalized"; head -c 600 $T/signed.json; exit 1; }
ASSET=$(jq -r '.credentialSubject["simpl:edcRegistration"]["simpl:assetId"]' $T/signed.json); CDEF=$(jq -r '.credentialSubject["simpl:edcRegistration"]["simpl:contractDefinitionId"]' $T/signed.json)
[ "$(hp -o $T/pub.json -w '%{http_code}' -X POST $B/v1/selfDescriptions/publications -H "Authorization: Bearer $JR" -H 'Content-Type: application/json' -d @$T/signed.json)" = 200 ] || { echo "FAIL publications"; exit 1; }
SD=$(jq -r .id $T/pub.json); echo "ok published $SD (asset $ASSET)"
MB=$(tok hc m.b cons); CC=https://participant.be.cons.simpl.test:8443/contract-consumption; PE=https://tls.participant.prov.simpl.test:8443/edc
N=$(hc -H "Authorization: Bearer $MB" "https://participant.be.cons.simpl.test:8443/xfsc-advsearch-be/v1/selfDescriptions?q=weather" | jq -r '.totalCount // 0'); echo "ok consumer search finds $N"
NB='{"assetId":"'$ASSET'","contractDefinitionId":"'$CDEF'","providerEndpoint":"'$PE'"}'
NID=$(hc -H "Authorization: Bearer $MB" -X POST $CC/v1/contracts -H 'Content-Type: application/json' -d "$NB" | jq -r '.contractNegotiationId')
for i in $(seq 1 40); do r=$(hc -H "Authorization: Bearer $MB" $CC/v1/contracts/$NID); st=$(echo "$r" | jq -r .state); [ "$st" = FINALIZED ] || [ "$st" = TERMINATED ] && break; sleep 2; done
AGR=$(echo "$r" | jq -r .contractAgreementId); echo "ok negotiation $st"
TB='{"providerEndpoint":"'$PE'","contractId":"'$AGR'","templateId":"5","dataDestination":{"type":"MinioS3","bucketName":"consumer-bucket","objectName":"weather-'$$'.csv","endpoint":"http://garage.simpl.test:3900"}}'
TID=$(hc -H "Authorization: Bearer $MB" -X POST $CC/v1/transfers -H 'Content-Type: application/json' -d "$TB" | jq -r .transferProcessId)
for i in $(seq 1 40); do ts=$(hc -H "Authorization: Bearer $MB" $CC/v1/transfers/$TID | jq -r .state); [ "$ts" = COMPLETED ] || [ "$ts" = TERMINATED ] && break; sleep 3; done; echo "ok transfer $ts"
NET=$(docker inspect -f '{{range $k,$v := .NetworkSettings.Networks}}{{$k}} {{end}}' "$(docker compose ps -q garage)" | awk '{print $1}')
GOT=$(docker run --rm --network "$NET" -e AWS_ACCESS_KEY_ID=GK00000000000000000000de01 -e AWS_SECRET_ACCESS_KEY=0000000000000000000000000000000000000000000000000000000000000de1 -e AWS_DEFAULT_REGION=us-east-1 --entrypoint aws amazon/aws-cli:latest --endpoint-url http://garage.simpl.test:3900 s3 cp s3://consumer-bucket/weather-$$.csv - 2>/dev/null | md5)
WANT=$(printf "station,date,temp_c\nUccle,2026-12-11,6.4\nOstend,2026-12-11,7.9\n" | md5)
E=$(python3 -c "import urllib.parse,sys;print(urllib.parse.quote(sys.argv[1],safe=''))" "$SD")
curl -s -o /dev/null -X POST -H 'User-Agent: x' -H 'User-Attributes: ["DATA_PROVIDER_PUBLISHER"]' "localhost:52410/self-descriptions/$E/revoke"; echo "ok offering revoked"
[ "$st" = FINALIZED ] && [ "$ts" = COMPLETED ] && [ "$GOT" = "$WANT" ] && [ "$N" -ge 1 ] && echo "ALL CHECKS PASSED (file in consumer-bucket identical)" || { echo "SOME CHECKS FAILED"; exit 1; }
