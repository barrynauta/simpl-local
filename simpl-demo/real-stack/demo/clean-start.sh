#!/bin/bash
# Clean start of the three stacks of the phase 3 demo: demo-onboarding, demo-offboarding (factory builds, ports +20000) and simpl-real.
# Touches only these three compose projects. Never touches ob-factory-run3-*, offb-factory-run1-*, graphiti or onecli.
set -eu
D="$(cd "$(dirname "$0")" && pwd)"; R="$(dirname "$D")"; B="$R/../builds"
export CERT_PASSWORD=changeit OFFBOARDING_DB_PASSWORD=offboarding-test-pw OFFBOARDING_DB_OWNER_PASSWORD=owner-test-pw OFFBOARDING_CLIENT_SECRET=offboarding-be-test-secret
echo "--- down (with volumes)"
docker compose -p simpl-real -f "$R/docker-compose.yml" down -v --remove-orphans 2>&1 | tail -2
docker compose -p demo-onboarding -f "$B/onboarding/compose.yaml" down -v --remove-orphans 2>&1 | tail -2
docker compose -p demo-offboarding -f "$B/offboarding/compose.yaml" down -v --remove-orphans 2>&1 | tail -2
rm -f "$R/.env" "$D/last-story.json"
# demo key pair for the tier2 keystore stub: generated locally, never committed
if [ ! -f "$R/stubs/demo-key.pem" ]; then
  openssl req -x509 -newkey rsa:2048 -nodes -days 365 -subj "/CN=demo-participant/O=Simpl demo" \
    -keyout "$R/stubs/demo-key.pem" -out "$R/stubs/demo-cert.pem" 2>/dev/null
fi
echo "--- up: onboarding, off-boarding (images are reused, nothing is rebuilt when they exist)"
docker compose -p demo-onboarding -f "$B/onboarding/compose.yaml" up -d --wait --wait-timeout 400 wiremock keycloak mailpit postgres backend backend-net ui 2>&1 | tail -3
docker compose -p demo-offboarding -f "$B/offboarding/compose.yaml" up -d --wait --wait-timeout 400 certs agents kafka keycloak postgres stubs backend ui 2>&1 | tail -3
# not started on purpose (memory): eIDAS-off backend and UI, backend-short, agent-untrusted
echo "--- up: real stack"
( cd "$R" && docker compose -p simpl-real up -d 2>&1 | tail -3 && sleep 5 && docker compose -p simpl-real up -d 2>&1 | tail -1 )
echo "--- waiting for the real stack (the smoke test waits for the schema sync, up to 4 minutes)"
bash "$R/smoke/smoke.sh" | tail -4
