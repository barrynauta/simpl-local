#!/usr/bin/env bash
# One entry point for the Contract Management test stack (build profile run 8).
#   ./stack.sh up              build the jars when needed, start everything, return when healthy (idempotent)
#   ./stack.sh down            stop the stack (volumes are kept)
#   ./stack.sh images          every image of the stack, one per line
#   ./stack.sh store-down-up   start a second Contract Manager with an unreachable store on port 8599
#   ./stack.sh store-down-down remove it
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose --env-file test.env -f docker-compose.yml)

build_jars() {
  local need=0
  for svc in contract-manager contract-ui; do
    local jar="$svc/target/$svc.jar"
    if [ ! -f "$jar" ] || [ -n "$(find common/src "$svc/src" pom.xml "$svc/pom.xml" -newer "$jar" -type f 2>/dev/null | head -1)" ]; then
      need=1
    fi
  done
  if [ "$need" = 1 ]; then
    ./mvnw -q -B -DskipTests package
  fi
}

running() {
  local healthy
  healthy=$("${COMPOSE[@]}" ps --format '{{.Service}} {{.Health}}' 2>/dev/null | grep -E '^(contract-manager|contract-ui) healthy$' | wc -l | tr -d ' ')
  [ "$healthy" = 2 ]
}

case "${1:-}" in
  up)
    build_jars
    if running && [ -z "${FORCE:-}" ]; then
      echo "stack already running"
      exit 0
    fi
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600 \
      postgres kafka minio keycloak stubs contract-ui contract-manager
    ;;
  down)
    "${COMPOSE[@]}" --profile storedown down --remove-orphans
    ;;
  images)
    "${COMPOSE[@]}" --profile storedown config --images | sort -u
    ;;
  store-down-up)
    build_jars
    "${COMPOSE[@]}" --profile storedown up -d --build contract-manager-store-down
    for _ in $(seq 1 90); do
      code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8599/contract/v1/usageContracts || true)
      if [ "$code" = 401 ]; then echo "store-down Contract Manager ready on 8599"; exit 0; fi
      sleep 1
    done
    echo "store-down Contract Manager did not start" >&2
    exit 1
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile storedown rm -sf contract-manager-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
