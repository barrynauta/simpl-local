#!/usr/bin/env bash
# The one entry point of the orchestrator for the Contract Management stack.
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose -p cm-factory-run4 -f docker-compose.yml)

wait_http() {
  local url=$1 tries=${2:-120}
  for _ in $(seq 1 "$tries"); do
    code=$(curl -s -o /dev/null -w '%{http_code}' "$url" || true)
    if [ "$code" != "000" ]; then return 0; fi
    sleep 1
  done
  echo "timeout waiting for $url" >&2
  return 1
}

case "${1:-}" in
  up)
    if [ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8590/health || true)" = "200" ] \
      && [ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8591/health || true)" = "200" ]; then
      echo "stack already running"
      exit 0
    fi
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600
    ;;
  down)
    "${COMPOSE[@]}" --profile store-down down -v --remove-orphans
    ;;
  images)
    "${COMPOSE[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    "${COMPOSE[@]}" --profile store-down up -d --no-build contract-manager-store-down
    wait_http http://localhost:8599/health 180
    for _ in $(seq 1 120); do
      code=$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8599/contract/v1/usageContracts || true)
      if [ "$code" = "401" ]; then exit 0; fi
      sleep 1
    done
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile store-down rm -sf contract-manager-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
