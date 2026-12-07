#!/usr/bin/env bash
# Offboarding stack control. Usage: bash stack.sh up | down | images | store-down-up | store-down-down
set -euo pipefail
cd "$(dirname "$0")"
export COMPOSE_PROJECT_NAME=offb-factory-run4
DC=(docker compose -f docker-compose.yml)

case "${1:-}" in
  up)
    "${DC[@]}" up -d --build --wait
    ;;
  down)
    "${DC[@]}" --profile store-down down -v --remove-orphans
    ;;
  images)
    "${DC[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    "${DC[@]}" --profile store-down up -d --build --wait backend-store-down
    ;;
  store-down-down)
    "${DC[@]}" --profile store-down rm -sf backend-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
