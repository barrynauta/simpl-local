#!/usr/bin/env bash
# One entry point for the stack (build.yaml): up, down, images, store-down-up, store-down-down, clean.
set -euo pipefail
cd "$(dirname "$0")"
DC=(docker compose -p offb-factory-run5 -f docker-compose.yml)
case "${1:-}" in
  up)
    "${DC[@]}" up -d --build --wait --wait-timeout 600
    ;;
  down)
    "${DC[@]}" --profile storedown down --remove-orphans
    ;;
  clean)
    "${DC[@]}" --profile storedown down --remove-orphans -v
    ;;
  images)
    "${DC[@]}" --profile storedown config --images | sort -u
    ;;
  store-down-up)
    "${DC[@]}" --profile storedown up -d --wait --wait-timeout 180 backend-storedown
    ;;
  store-down-down)
    "${DC[@]}" --profile storedown rm -s -f backend-storedown
    ;;
  *)
    echo "usage: $0 up|down|clean|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
