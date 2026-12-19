#!/usr/bin/env bash
# The one entry point for the stack (build profile): up, down, images, store-down-up, store-down-down.
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose -f docker-compose.yml)

case "${1:-}" in
  up)
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600
    ;;
  down)
    "${COMPOSE[@]}" --profile store-down down --remove-orphans
    ;;
  images)
    "${COMPOSE[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    "${COMPOSE[@]}" --profile store-down up -d --wait --wait-timeout 300 contract-manager-store-down
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile store-down rm -sf contract-manager-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
