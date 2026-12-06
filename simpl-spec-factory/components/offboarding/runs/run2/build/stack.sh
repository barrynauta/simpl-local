#!/usr/bin/env bash
# Stack control for offb-factory-run2. Usage: ./stack.sh up|down|images|store-down-up|store-down-down
set -euo pipefail
cd "$(dirname "$0")"
compose() { docker compose -p offb-factory-run2 -f docker-compose.yml "$@"; }

secrets() {
  if [ ! -f .env ]; then
    umask 077
    {
      echo "OFFBOARDING_DB_OWNER_PASSWORD=$(openssl rand -hex 24)"
      echo "OFFBOARDING_DB_APP_PASSWORD=$(openssl rand -hex 24)"
      echo "OFFBOARDING_CLIENT_SECRET=$(openssl rand -hex 24)"
      echo "KEYCLOAK_ADMIN_PASSWORD=$(openssl rand -hex 24)"
    } > .env
  fi
}

case "${1:-}" in
  up)
    secrets
    compose up -d --build --wait
    ;;
  down)
    compose --profile store-down down
    ;;
  images)
    compose --profile store-down config --images | sort -u | while read -r img; do
      digest=$(docker image inspect --format '{{index .RepoDigests 0}}' "$img" 2>/dev/null || true)
      id=$(docker image inspect --format '{{.Id}}' "$img" 2>/dev/null || echo "not built")
      echo "$img ${digest:-$id}"
    done
    ;;
  store-down-up)
    secrets
    compose --profile store-down up -d --wait backend-store-down
    ;;
  store-down-down)
    compose --profile store-down rm -sf backend-store-down
    ;;
  *)
    echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
