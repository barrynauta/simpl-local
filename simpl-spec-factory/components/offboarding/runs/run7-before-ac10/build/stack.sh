#!/usr/bin/env bash
# Control script of the Offboarding test stack (compose project offb-factory-run7). Works from any directory.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")"
DC=(docker compose --project-name offb-factory-run7 -f docker-compose.yml)

case "${1:-}" in
  up)    # idempotent: running containers stay, changed ones are recreated; waits until every service is healthy
    "${DC[@]}" up -d --build --wait --wait-timeout 600
    ;;
  down)  # removes the containers and networks of this project only; named volumes (certs, store) are kept
    "${DC[@]}" --profile store-down down --remove-orphans
    ;;
  images) # every image of the stack, one per line (built ones included)
    "${DC[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    "${DC[@]}" --profile store-down up -d --build --wait --wait-timeout 300 backend-store-down
    for _ in $(seq 1 60); do
      # only the API port is published; an answer of 401 without a token shows the process serves requests
      if [[ "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:8489/v1/participants/00000000-0000-4000-8000-000000000000/offboardings -X POST)" == "401" ]]; then
        echo "backend-store-down answers on 8489"; exit 0
      fi
      sleep 2
    done
    echo "backend-store-down did not answer on 8489" >&2; exit 1
    ;;
  store-down-down)
    "${DC[@]}" --profile store-down rm -sf backend-store-down
    ;;
  *)
    echo "usage: $0 up | down | images | store-down-up | store-down-down" >&2; exit 2
    ;;
esac
