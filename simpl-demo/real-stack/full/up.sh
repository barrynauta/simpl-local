#!/bin/bash
# Start the stack (phases 0 to 4). The state folder for the EJBCA keystore must exist and be writable for the EJBCA user.
cd "$(dirname "$0")"
mkdir -p state/ejbca-out && chmod 777 state/ejbca-out
# Phase 5: the GA client certificate for the contract manager route (needs EJBCA up; ga-cert.sh waits for it, see PHASE-5-LOG.md)
[ -f state/offboarding/ga-client.pem ] || { docker compose up -d ejbca >/dev/null 2>&1; ./offboarding/ga-cert.sh; }
docker compose up -d "$@"
# Phase 3: the two agents (provider, consumer). Onboards the participants and runs the credential flow, idempotent. Skip with NO_AGENTS=1.
if [ -z "${NO_AGENTS:-}" ] && [ "$#" = 0 ]; then
  for x in prov cons; do ./agents-init.sh $x; done
fi
# Phase 4: the catalogue chain and the data parts start with `docker compose up -d` above (COMPOSE_FILE in .env); the EDCs need the AP participant ids (D50), so they are set
# (and the EDCs recreated) once the participants are onboarded. The services that call the authority Tier 2 retry until the credentials are installed.
if [ -z "${NO_AGENTS:-}" ] && [ "$#" = 0 ]; then ./catalogue/set-ids.sh; fi
