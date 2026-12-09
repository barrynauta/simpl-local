#!/bin/bash
# Phase 4 (D50): the EDC participant id must be the participant id of the agent's Authentication Provider. The edc-connector-adapter writes that id as odrl:assigner into the
# policy it registers, and EDC compares the agreement policy (assigner = edc.participant.id) with the offer. Writes PROV_PARTICIPANT_ID and CONS_PARTICIPANT_ID into .env
# and recreates the EDCs and their adapters when one of them changed (phase 3 smoke onboards a new consumer participant each run). Idempotent.
cd "$(dirname "$0")/.."
P=$(curl -fsS localhost:52205/tier1/v2/participant | jq -r .id); C=$(curl -fsS localhost:52305/tier1/v2/participant | jq -r .id)
[ -n "$P" ] && [ -n "$C" ] || { echo "APs not reachable" >&2; exit 1; }
touch .env
CUR_P=$(grep '^PROV_PARTICIPANT_ID=' .env | cut -d= -f2); CUR_C=$(grep '^CONS_PARTICIPANT_ID=' .env | cut -d= -f2); CUR_M=$(grep '^OFFB_ADDRESS_MAP=' .env | cut -d= -f2-)
# Phase 5 (D64): with the Off-boarding compose file merged, the EDCs also get the membership guard: status URL of the shim and the address map (Tier 2 protocol address -> AP participant id)
OFFB_URL=""; OFFB_MAP=""
if grep -q 'docker-compose.offboarding.yml' .env; then
  OFFB_URL='http://offboarding-shim:8080/idp/tier1/v2/participants/{id}/status'
  OFFB_MAP="https://tls.participant.prov.simpl.test:8443/edc/protocol=$P,https://tls.participant.cons.simpl.test:8443/edc/protocol=$C"
fi
[ "$P" = "$CUR_P" ] && [ "$C" = "$CUR_C" ] && [ "$OFFB_MAP" = "$CUR_M" ] && { echo "participant ids unchanged"; exit 0; }
grep -v '^\(PROV\|CONS\)_PARTICIPANT_ID=\|^OFFB_' .env > .env.new; printf 'PROV_PARTICIPANT_ID=%s\nCONS_PARTICIPANT_ID=%s\nOFFB_STATUS_URL=%s\nOFFB_ADDRESS_MAP=%s\n' "$P" "$C" "$OFFB_URL" "$OFFB_MAP" >> .env.new; mv .env.new .env
docker compose up -d --force-recreate edc-prov edc-cons edc-connector-adapter-prov edc-connector-adapter-cons >/dev/null 2>&1
# the Tier 2 gateways resolve the EDC address once: a recreated EDC has a new IP, restart them (one after the other, after the APs, D50)
for x in prov cons; do docker compose restart tier2-gateway-$x >/dev/null 2>&1; until [ "$(docker inspect -f '{{.State.Health.Status}}' simpl-full-tier2-gateway-$x-1)" = healthy ]; do sleep 3; done; done
for x in prov cons; do until [ "$(docker inspect -f '{{.State.Health.Status}}' simpl-full-edc-$x-1)" = healthy ] && [ "$(docker inspect -f '{{.State.Health.Status}}' simpl-full-edc-connector-adapter-$x-1)" = healthy ]; do sleep 3; done; done
echo "participant ids set: prov=$P cons=$C (EDCs recreated)"
