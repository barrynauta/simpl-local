#!/bin/bash
# Phase 5: the provider agent must hold an ACTIVE participant. After smoke-phase5.sh (or a manual off-boarding) the provider participant is OFFBOARDED, its credential revoked and its
# self-descriptions revoked, so every check that needs a working provider (smoke-phase3.sh, smoke-phase4.sh) calls this first: when the Off-boarding status of the AP participant
# is not ACTIVE (or the status cannot be read), a fresh provider is onboarded (reonboard-provider.sh, about 2 minutes). Otherwise it does nothing.
cd "$(dirname "$0")/.."
docker ps --format '{{.Names}}' | grep -q '^simpl-full-offboarding-shim-1$' || exit 0     # no Off-boarding wiring running: nothing to check
PID=$(curl -fsS -m 5 localhost:52205/tier1/v2/participant 2>/dev/null | jq -r '.id // empty')
ST=$(docker exec simpl-full-offboarding-shim-1 wget -qO- "http://127.0.0.1:8080/idp/tier1/v2/participants/$PID/status" 2>/dev/null | jq -r '.status // empty')
if [ "$ST" = ACTIVE ]; then echo "ensure-provider: participant $PID is ACTIVE"; exit 0; fi
echo "ensure-provider: provider participant '$PID' has status '${ST:-unknown}', onboarding a fresh provider"
./offboarding/reonboard-provider.sh
