#!/usr/bin/env bash
# The one entry point the orchestrator uses for the Onboarding stack (build profile: compose project ob-factory-run1).
#   ./stack.sh up              start the stack; returns when it is usable; does nothing if it already runs
#   ./stack.sh down            stop the stack and remove its containers and volumes
#   ./stack.sh images          print every image of the stack, one per line
#   ./stack.sh store-down-up   start a second backend whose store is unreachable, API on host port 8399
#   ./stack.sh store-down-down remove that second backend
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose -p ob-factory-run1 -f docker-compose.yml)
SERVICES=(postgres keycloak mailpit wiremock backend ui)

running() {
  local svc
  for svc in "${SERVICES[@]}"; do
    local id; id=$("${COMPOSE[@]}" ps -q "$svc" 2>/dev/null || true)
    [ -n "$id" ] || return 1
    local health; health=$(docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' "$id" 2>/dev/null || true)
    [ "$health" = healthy ] || return 1
  done
}

case "${1:-}" in
  up)
    if running; then echo "stack already running"; exit 0; fi
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600 "${SERVICES[@]}"
    ;;
  down)
    "${COMPOSE[@]}" --profile store-down down -v --remove-orphans
    ;;
  images)
    "${COMPOSE[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    "${COMPOSE[@]}" --profile store-down up -d --no-deps --wait --wait-timeout 300 backend-store-down
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile store-down rm -s -f backend-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
