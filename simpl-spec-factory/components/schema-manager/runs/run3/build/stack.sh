#!/usr/bin/env bash
# Starts and stops the Schema Manager stack of this build (compose project sm-factory-run2).
#   bash stack.sh up               build and start the stack, wait until every service is healthy
#   bash stack.sh down             stop the stack and remove its containers, network and volumes
#   bash stack.sh images           list the images of the stack (for the security scan)
#   bash stack.sh store-down-up    start a second backend on port 8299 whose store cannot be reached
#   bash stack.sh store-down-down  stop that second backend
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose -p sm-factory-run2 -f docker-compose.yml)

ensure_env() {
  if [ ! -f .env ]; then
    umask 077
    {
      echo "FUSEKI_PASSWORD=$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 32)"
      echo "KEYCLOAK_ADMIN_PASSWORD=$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 32)"
    } > .env
  fi
}

case "${1:-}" in
  up)
    ensure_env
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600
    echo "API http://localhost:8296/v1  UI http://localhost:4533  Keycloak http://localhost:8293  Mailpit http://localhost:8295"
    ;;
  down)
    "${COMPOSE[@]}" --profile store-down down -v --remove-orphans
    ;;
  images)
    ensure_env
    "${COMPOSE[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    ensure_env
    "${COMPOSE[@]}" --profile store-down up -d --wait --wait-timeout 300 backend-store-down
    echo "Backend with an unreachable store: http://localhost:8299/v1"
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile store-down rm -s -f backend-store-down
    ;;
  *)
    echo "usage: bash stack.sh up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
