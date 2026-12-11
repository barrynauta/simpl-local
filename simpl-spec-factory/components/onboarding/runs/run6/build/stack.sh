#!/usr/bin/env bash
# Onboarding build stack. Commands: up, down, images, store-down-up, store-down-down.
# 'up' is idempotent and returns when the stack is usable (gateway, Keycloak realms, backend, UI).
set -euo pipefail
cd "$(dirname "$0")"
P=ob-factory-run6
DC=(docker compose -p "$P" -f docker-compose.yml)

ensure_env() {
  # Secrets come from the environment. The test realm's client secrets are those of the imported test realms.
  if [ ! -f .env ]; then
    umask 077
    {
      echo "ONBOARDING_DB_PASSWORD=$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 24)"
      echo "KEYCLOAK_SERVICE_CLIENT_SECRET=etpHbOnfoRQIXzzBUoa9gEPp2ophrqCS"
      echo "KEYCLOAK_NOTARY_CLIENT_SECRET=WDpMKLOXhs6xLPRwphzihHmhJBYOVLUZ"
    } > .env
  fi
  set -a; . ./.env; set +a
}

profiles() {
  if [ -f ui/Dockerfile ]; then echo "--profile ui"; fi
}

wait_for() { # url, name, seconds
  local url=$1 name=$2 max=${3:-300} i=0
  until curl -fs -o /dev/null "$url"; do
    i=$((i + 2)); if [ "$i" -ge "$max" ]; then echo "timeout waiting for $name ($url)" >&2; exit 1; fi
    sleep 2
  done
  echo "$name is up"
}

python_bin() {
  if python3 -c 'import requests' 2>/dev/null; then echo python3; return; fi
  if [ ! -x .venv/bin/python ]; then python3 -m venv .venv && .venv/bin/pip -q install requests==2.32.5; fi
  echo .venv/bin/python
}

up() {
  ensure_env
  # shellcheck disable=SC2046
  "${DC[@]}" $(profiles) up -d --build --wait --wait-timeout 600 \
    postgres keycloak stubs mailpit apprise backend backend-eidas-off
  # shellcheck disable=SC2046
  "${DC[@]}" $(profiles) up -d --build tier1-gateway $( [ -f ui/Dockerfile ] && echo ui ui-eidas-off )
  wait_for http://localhost:8393/realms/onboarding keycloak 300
  local py; py=$(python_bin)
  KEYCLOAK_ADMIN_URL=http://localhost:8393 "$py" iaa-slice/setup-realm.py
  KEYCLOAK_ADMIN_URL=http://localhost:8393 "$py" iaa-slice/setup-ui-client.py
  wait_for http://localhost:8396/actuator/health gateway 300
  wait_for http://localhost:8396/onboardingApplicantApi/v1/participantTypes "gateway route to backend" 180
  wait_for http://localhost:8397/actuator/health backend 120
  wait_for http://localhost:8394/actuator/health backend-eidas-off 120
  wait_for http://localhost:8395/api/v1/info mailpit 60
  wait_for http://localhost:8390/__admin/health stubs 60
  if [ -f ui/Dockerfile ]; then
    wait_for http://localhost:4633/ ui 120
    wait_for http://localhost:4634/ ui-eidas-off 120
  fi
  echo "stack is up"
}

case "${1:-}" in
  up) up ;;
  down)
    ensure_env
    "${DC[@]}" --profile ui --profile store-down down -v --remove-orphans ;;
  images)
    ensure_env >/dev/null
    "${DC[@]}" --profile ui --profile store-down config --images | sort -u ;;
  store-down-up)
    ensure_env
    "${DC[@]}" --profile store-down up -d --wait --wait-timeout 300 backend-store-down
    wait_for http://localhost:8399/actuator/health/liveness backend-store-down 120 ;;
  store-down-down)
    ensure_env
    "${DC[@]}" --profile store-down rm -sf backend-store-down ;;
  *) echo "usage: $0 up|down|images|store-down-up|store-down-down" >&2; exit 2 ;;
esac
