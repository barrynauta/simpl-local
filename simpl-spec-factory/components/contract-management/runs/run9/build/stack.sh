#!/usr/bin/env bash
# The one entry point of the orchestrator for the Contract Management test stack.
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose -f docker-compose.yml)

case "${1:-}" in
  up)
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600
    ;;
  down)
    "${COMPOSE[@]}" --profile storedown down --remove-orphans
    ;;
  images)
    "${COMPOSE[@]}" --profile storedown config --images | sort -u
    ;;
  store-down-up)
    "${COMPOSE[@]}" --profile storedown up -d --no-deps --wait --wait-timeout 300 contract-manager-store-down
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile storedown rm -s -f contract-manager-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
