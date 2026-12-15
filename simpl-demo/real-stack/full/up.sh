#!/bin/bash
# Start the stack (phases 0 to 5). Idempotent; after reset.sh it brings a wiped stack to the state smoke-phase5.sh expects, with no hand steps (15 Dec 2026).
# Order matters on a fresh stack:
#   1. compose up: on a wipe this stops early, because the agents' Authentication Providers stay unhealthy until agents-init.sh has given them
#      a credential, and services that depend on them stay in "Created". That is expected here, so a failure is tolerated.
#   2. the database of the Off-boarding run 7 build (overlay docker-compose.offboarding-run7.yml in COMPOSE_FILE); offboarding-db-init only makes run 5's.
#   3. phase 3: the two agents (provider, consumer), onboarded with their credentials. Skip with NO_AGENTS=1.
#   4. phase 4: the EDCs need the AP participant ids (D50), set by catalogue/set-ids.sh.
#   5. phase 5: the GA client certificate for the agent calls (ga-cert.sh). It needs EJBCA fully configured, which is only true after step 1, so it
#      cannot run before compose up (that is what broke the 15 Dec rebuild).
#   6. compose up again with --wait: starts everything left in "Created" and fails loudly if a service stays unhealthy.
cd "$(dirname "$0")"
mkdir -p state/ejbca-out && chmod 777 state/ejbca-out
if [ "$#" -gt 0 ]; then exec docker compose up -d "$@"; fi
docker compose up -d || echo "up.sh: first start incomplete (expected on a fresh stack), continuing"
if grep -q 'docker-compose.offboarding-run7.yml' .env; then
  for _ in $(seq 1 30); do docker compose exec -T postgres pg_isready -U postgres >/dev/null 2>&1 && break; sleep 5; done
  docker compose exec -T postgres sh -c '
    psql -v ON_ERROR_STOP=1 -U postgres -d postgres -tc "SELECT 1 FROM pg_database WHERE datname='"'"'offboarding7'"'"'" | grep -q 1 && exit 0
    psql -v ON_ERROR_STOP=1 -U postgres -d postgres -c "CREATE DATABASE offboarding7 OWNER offboarding_owner"' && echo "up.sh: database offboarding7 ready"
  docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -d offboarding7 -c "GRANT CONNECT ON DATABASE offboarding7 TO offboarding, offboarding_retention; ALTER SCHEMA public OWNER TO offboarding_owner; GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;" >/dev/null && echo "up.sh: grants on offboarding7 set"   # same as offboarding/run7/switch.sh
fi
if [ -z "${NO_AGENTS:-}" ]; then
  for x in prov cons; do ./agents-init.sh $x; done
  ./catalogue/set-ids.sh
fi
for i in 1 2 3; do ./offboarding/ga-cert.sh && break; echo "up.sh: ga-cert attempt $i failed, EJBCA not ready yet"; sleep 30; done
[ -f state/offboarding/ga-client.pem ] || { echo "up.sh: no GA client certificate, the Off-boarding service cannot call agents"; exit 1; }
docker compose up -d --wait --wait-timeout 900
docker compose restart offboarding-be >/dev/null   # it read the certificate folder before ga-cert.sh filled it
docker compose up -d --wait --wait-timeout 600 offboarding-be
echo "up.sh: stack up"
