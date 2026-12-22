#!/usr/bin/env bash
# The test stack of the DOME Marketplace Bridge. See docs/README.md.
set -euo pipefail
cd "$(dirname "$0")/stack"

READY=http://localhost:8697/actuator/health/readiness
STORE_DOWN=http://localhost:8699/domeBridge/v1/openapi.yaml

secret() { LC_ALL=C tr -dc 'a-zA-Z0-9' </dev/urandom | dd bs=1 count=32 2>/dev/null; }

# Made once per checkout, kept out of version control.
prepare_env() {
  if [ ! -f .env ]; then
    (umask 077; {
      echo "DB_PASSWORD=$(secret)"
      echo "BRIDGE_CLIENT_SECRET=$(secret)"
      echo "BRIDGE_VAULT_TOKEN=$(secret)"
      echo "KEYCLOAK_ADMIN_PASSWORD=$(secret)"
    } >.env)
  fi
}

answers() { curl -fsS -o /dev/null --max-time 3 "$1" 2>/dev/null; }

restart_bridge() { docker compose up -d --no-deps --no-build --force-recreate --wait bridge; }

usage() {
  cat <<'TEXT'
stack.sh up                       build and start the stack; returns when it is usable
stack.sh down                     stop the stack and remove its data
stack.sh images                   list every image of the stack
stack.sh logs [service]           print the logs (service: bridge, dome, schemas, postgres, keycloak, openbao)
stack.sh schema-forget            restart only the Bridge, so it reads the schemas again (E7)
stack.sh quick-search [a,b,...]   restart only the Bridge with these quick-search attributes; none: the default (E8)
stack.sh environments none|default  restart only the Bridge without DOME environments, or with the default ones
stack.sh bridge-kill              kill the Bridge without a clean stop
stack.sh bridge-start             start the Bridge again and wait until it is ready
stack.sh store-down-up            start a second Bridge with an unreachable store, API on port 8699
stack.sh store-down-down          stop the second Bridge
TEXT
}

prepare_env
case "${1:-}" in
  up)
    if answers "$READY" && [ "$(docker compose ps --status running --services | grep -cxE 'postgres|keycloak|openbao|dome|schemas|bridge')" = 6 ]; then
      echo "The stack is already running"
    else
      docker compose build
      docker compose up -d --wait bridge
      echo "The stack is ready: http://localhost:8696/domeBridge/v1"
    fi ;;
  down) docker compose --profile store-down down -v --remove-orphans ;;
  images) docker compose --profile store-down config --images | sort -u ;;
  logs) shift; docker compose --profile store-down logs --no-log-prefix "$@" ;;
  schema-forget) restart_bridge ;;
  quick-search) QUICK_SEARCH="${2:-}" restart_bridge ;;
  environments)
    case "${2:-}" in
      none) ENVIRONMENT_0="" ENVIRONMENT_1="" restart_bridge ;;
      default) restart_bridge ;;
      *) usage; exit 2 ;;
    esac ;;
  bridge-kill) docker compose kill bridge ;;
  bridge-start) docker compose start bridge; docker compose up -d --no-deps --no-build --no-recreate --wait bridge ;;
  store-down-up)
    docker compose --profile store-down up -d --no-deps --no-build --wait bridge-store-down
    answers "$STORE_DOWN" ;;
  store-down-down) docker compose --profile store-down rm -sf bridge-store-down ;;
  *) usage; exit 2 ;;
esac
