#!/usr/bin/env bash
# One entry point for the onboarding stack.
#   up               build and start everything, wait until all health checks pass
#   down             stop and remove the containers (the database volume is kept)
#   images           list the images of the stack with their digests
#   store-down-up    start the backend with an unreachable store on port 8399 (D55)
#   store-down-down  stop that backend again
#   backup           write a pg_dump of the database to ./backup
#   restore FILE     restore a dump from ./backup
set -euo pipefail
cd "$(dirname "$0")"
DC=(docker compose -f compose.yaml)

case "${1:-}" in
  up) "${DC[@]}" up -d --build --wait ;;
  down) "${DC[@]}" --profile store-down down --remove-orphans ;;
  images) "${DC[@]}" --profile store-down config --images | sort -u | while read -r img; do
            printf '%s\t%s\n' "$img" "$(docker image inspect "$img" --format '{{.Id}}' 2>/dev/null || echo 'not built')"
          done ;;
  store-down-up) "${DC[@]}" --profile store-down up -d --wait onboarding-be-store-down ;;
  store-down-down) "${DC[@]}" --profile store-down rm -sf onboarding-be-store-down ;;
  backup)
    f="onboarding-$(date -u +%Y%m%dT%H%M%SZ).dump"
    "${DC[@]}" exec -T postgres pg_dump -U onboarding -d onboarding -Fc -f "/backup/$f"
    echo "backup/$f" ;;
  restore)
    [ -n "${2:-}" ] || { echo "usage: $0 restore <file in backup/>" >&2; exit 2; }
    "${DC[@]}" exec -T postgres pg_restore -U onboarding -d onboarding --clean --if-exists "/backup/$(basename "$2")" ;;
  *) sed -n '2,10p' "$0"; exit 2 ;;
esac
