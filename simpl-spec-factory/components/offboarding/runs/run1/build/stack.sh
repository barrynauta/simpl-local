#!/usr/bin/env bash
# Entry point of the orchestrator for the Offboarding stack (build.yaml).
set -euo pipefail
cd "$(dirname "$0")"
export COMPOSE_PROJECT_NAME=offb-factory-run1
DC="docker compose -p offb-factory-run1"
case "${1:-}" in
  up)
    if [ "$(docker inspect -f '{{.State.Health.Status}}' offb-factory-run1-backend-1 2>/dev/null || true)" = "healthy" ]; then
      if [ "$(docker inspect -f '{{.State.Health.Status}}' offb-factory-run1-ui-1 2>/dev/null || true)" = "healthy" ]; then
        echo "stack already running"; exit 0
      fi
      # backends already up: build and start only the UI, without touching the running services
      $DC up -d --build --wait --wait-timeout 300 --no-deps ui; exit 0
    fi
    $DC up -d --build --wait --wait-timeout 600 ;;
  down)
    $DC --profile store-down down --remove-orphans ;;
  images)
    $DC --profile store-down config --images | sort -u ;;
  ui-up)
    $DC up -d --build --wait --wait-timeout 300 --no-deps ui ;;
  store-down-up)
    $DC --profile store-down up -d --build --wait --wait-timeout 300 --no-deps backend-store-down ;;
  store-down-down)
    $DC --profile store-down rm -sf backend-store-down ;;
  *)
    echo "usage: $0 up|down|images|ui-up|store-down-up|store-down-down" >&2; exit 2 ;;
esac
