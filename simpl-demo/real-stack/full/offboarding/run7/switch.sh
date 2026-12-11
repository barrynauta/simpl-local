#!/bin/bash
# Switches the Off-boarding service of simpl-full between the factory runs: switch.sh run7 | run5. Only offboarding-be and offboarding-ui are recreated.
set -euo pipefail
cd "$(dirname "$0")/../.."
BASE=docker-compose.yml:docker-compose.agents.yml:docker-compose.catalogue.yml:docker-compose.offboarding.yml
case "${1:-}" in
  run7)
    docker compose -p simpl-full exec -T postgres sh -c '
      psql -v ON_ERROR_STOP=1 -U postgres -d postgres -tc "SELECT 1 FROM pg_database WHERE datname='"'"'offboarding7'"'"'" | grep -q 1 ||
        psql -v ON_ERROR_STOP=1 -U postgres -d postgres -c "CREATE DATABASE offboarding7 OWNER offboarding_owner"
      psql -v ON_ERROR_STOP=1 -U postgres -d offboarding7 -c "GRANT CONNECT ON DATABASE offboarding7 TO offboarding, offboarding_retention; ALTER SCHEMA public OWNER TO offboarding_owner; GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;"'
    export COMPOSE_FILE=$BASE:docker-compose.offboarding-run7.yml ;;
  run5) export COMPOSE_FILE=$BASE ;;
  *) echo "usage: $0 run7|run5" >&2; exit 2 ;;
esac
SVC="offboarding-be offboarding-ui"; [ "$1" = run7 ] && SVC="tier2-gateway-prov tier2-gateway-cons $SVC"   # run5: the gateways keep their extra address, harmless
docker compose -p simpl-full up -d --no-deps --force-recreate --wait --wait-timeout 900 $SVC
docker compose -p simpl-full ps offboarding-be offboarding-ui --format '{{.Name}} {{.Image}} {{.Status}}'
