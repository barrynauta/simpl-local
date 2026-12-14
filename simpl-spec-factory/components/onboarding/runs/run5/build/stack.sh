#!/usr/bin/env bash
# Onboarding run 5 test stack. Subcommands: up | down | images | store-down-up | store-down-down | status
set -euo pipefail
cd "$(dirname "$0")"
P=ob-factory-run5
DC=(docker compose -p "$P" -f compose.yaml)
set -a; . ./.env; set +a

wait_for() { # url, name, seconds
  local url=$1 name=$2 max=${3:-180} i=0
  printf 'waiting for %s ' "$name"
  until curl -fsS -o /dev/null "$url"; do
    i=$((i + 2)); if [ "$i" -ge "$max" ]; then echo " TIMEOUT ($url)"; return 1; fi
    printf '.'; sleep 2
  done
  echo ' up'
}

up() {
  "${DC[@]}" build backend ui
  "${DC[@]}" up -d postgres keycloak stubs mailpit apprise
  wait_for http://localhost:8393/realms/master "keycloak" 240
  KEYCLOAK_ADMIN_URL=http://localhost:8393 python3 scripts/setup-realm.py
  KEYCLOAK_ADMIN_URL=http://localhost:8393 python3 scripts/setup-onboarding-extras.py
  "${DC[@]}" up -d backend tier1-gateway
  wait_for http://localhost:8397/actuator/health "backend" 240
  "${DC[@]}" up -d backend-eidas-off ui ui-eidas-off
  wait_for http://localhost:8396/actuator/health "gateway" 240
  wait_for http://localhost:8394/actuator/health "backend (eIDAS off)" 240
  wait_for http://localhost:4633/healthz "ui" 120
  wait_for http://localhost:4634/healthz "ui (eIDAS off)" 120
  wait_for http://localhost:8390/__admin/health "stubs" 60
  wait_for http://localhost:8395/api/v1/info "mailpit" 60
  status
}

status() { "${DC[@]}" --profile store-down ps; }

case "${1:-}" in
  up) up ;;
  down) "${DC[@]}" --profile store-down down -v --remove-orphans ;;
  images) "${DC[@]}" --profile store-down config --images | sort -u | while read -r img; do
            printf '%s\t%s\n' "$img" "$(docker image inspect --format '{{index .RepoDigests 0}}' "$img" 2>/dev/null || echo '(local build)')"
          done ;;
  store-down-up) "${DC[@]}" --profile store-down up -d backend-store-down
                 wait_for http://localhost:8399/actuator/health/liveness "backend (store down)" 180 ;;
  store-down-down) "${DC[@]}" --profile store-down rm -sf backend-store-down ;;
  status) status ;;
  *) echo "usage: $0 up|down|images|store-down-up|store-down-down|status"; exit 2 ;;
esac
