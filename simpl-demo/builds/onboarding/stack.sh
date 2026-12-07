#!/usr/bin/env bash
# Starts and stops the Onboarding stack (compose project ob-factory-run3).
#   up               build and start everything, wait until every health check is green
#   down             stop everything and remove the containers and the database volume
#   images           list the images of the stack (for the Trivy scan)
#   store-down-up    start the second backend on port 8399 whose store is unreachable (D55)
#   store-down-down  stop that backend again
set -euo pipefail
cd "$(dirname "$0")"

compose() { docker compose -f compose.yaml "$@"; }

check_assets() {
  local missing=0
  for f in stack/tls/test-ca.pem stack/tls/localhost.p12 stack/eidas/trust-list.pem \
           stack/keycloak/realm-simpl.json stack/wiremock/__files/eidas-valid.json \
           stack/wiremock/__files/eidas-tampered.json; do
    [[ -f "$f" ]] || { echo "missing test asset: $f" >&2; missing=1; }
  done
  if [[ $missing -ne 0 ]]; then
    echo "regenerate with tools/make-test-pki.sh, python3 tools/make-realm.py and tools/eidas-signer (see docs/README.md)" >&2
    exit 1
  fi
}

case "${1:-}" in
  up)
    check_assets
    compose up -d --build --wait
    echo "stack is up: API http://localhost:8396, UI http://localhost:4633"
    ;;
  down)
    compose --profile store-down down -v --remove-orphans
    ;;
  images)
    compose --profile store-down config --images | sort -u
    ;;
  store-down-up)
    if ! docker image inspect ob-factory-run3-backend:local >/dev/null 2>&1; then
      compose build backend
    fi
    compose --profile store-down up -d --wait --no-deps backend-store-down
    echo "store-down backend is up on http://localhost:8399"
    ;;
  store-down-down)
    compose --profile store-down rm -s -f backend-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
