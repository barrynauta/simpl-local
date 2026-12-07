#!/bin/bash
# Control script for the offb-factory-run3 test stack. Run from anywhere.
set -euo pipefail
cd "$(dirname "$0")"
export COMPOSE_FILE="docker-compose.yml:compose.store-down.yml"
case "${1:-}" in
  up) docker compose up -d --build --wait ;;
  down) docker compose --profile store-down down ;;
  clean) docker compose --profile store-down down -v ;;
  images) docker compose --profile store-down config --images | sort -u ;;
  store-down-up) docker compose --profile store-down up -d --wait backend-store-down ;;
  store-down-down) docker compose --profile store-down rm -sf backend-store-down ;;
  *) echo "usage: $0 {up|down|clean|images|store-down-up|store-down-down}" >&2; exit 2 ;;
esac
