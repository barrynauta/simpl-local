#!/usr/bin/env bash
# Offboarding test stack (E101-E125). Usage:
#   ./stack.sh up              build and start the full stack, then run smoke.sh
#   ./stack.sh down            stop and remove the stack
#   ./stack.sh store-down-up   start the backend with an unreachable store (port 8489)
#   ./stack.sh store-down-down stop the store-down backend
set -euo pipefail

cd "$(dirname "$0")"

COMPOSE=(docker compose)

up() {
  python3 scripts/gen-certs.py
  python3 keycloak/gen-realms.py
  python3 scripts/gen-stubs.py
  if [ ! -f stubs-extension/target/offboarding-stubs-extension-1.0.0.jar ]; then
    mvn -q -f stubs-extension/pom.xml package -DskipTests
  fi
  "${COMPOSE[@]}" build backend backend-short ui
  "${COMPOSE[@]}" up -d postgres keycloak kafka stubs agents agents-tls agent-untrusted agent-private
  "${COMPOSE[@]}" up -d backend backend-short ui

  # Wait for Keycloak, then set the test user passwords.
  for i in $(seq 1 60); do
    if curl -fsS http://localhost:8483/realms/simpl/.well-known/openid-configuration >/dev/null 2>&1; then
      break
    fi
    sleep 2
  done
  # Keycloak's admin API is briefly unresponsive right after the realm import (the
  # .well-known check passes before the admin endpoints are ready). The setup script is
  # idempotent, so retry until the test users are set up.
  keycloak_ready=0
  for i in $(seq 1 10); do
    if bash scripts/keycloak-setup.sh; then
      keycloak_ready=1
      break
    fi
    echo "keycloak-setup attempt $i failed; retrying in 3s" >&2
    sleep 3
  done
  if [ "$keycloak_ready" != "1" ]; then
    echo "keycloak-setup failed after 10 attempts" >&2
    exit 1
  fi

  # Ensure the notifications topic exists.
  for i in $(seq 1 30); do
    if "${COMPOSE[@]}" exec -T kafka /opt/kafka/bin/kafka-topics.sh \
        --bootstrap-server kafka:9092 --create --if-not-exists --topic notifications --partitions 1 --replication-factor 1 >/dev/null 2>&1; then
      break
    fi
    sleep 2
  done

  # Recreate the agents container once so its upstreams re-resolve (E119).
  "${COMPOSE[@]}" restart agents-tls
  sleep 2

  # Wait for the backend to be live before the smoke run (its boot takes longer than the
  # infrastructure it depends on; the compose healthcheck alone does not gate the smoke).
  for i in $(seq 1 60); do
    if curl -fsS http://localhost:8487/health/liveness >/dev/null 2>&1; then
      break
    fi
    sleep 2
  done
  bash smoke.sh
}

down() {
  "${COMPOSE[@]}" down
}

store_down_up() {
  "${COMPOSE[@]}" --profile store-down up -d backend-store-down
}

store_down_down() {
  "${COMPOSE[@]}" --profile store-down stop backend-store-down
  "${COMPOSE[@]}" --profile store-down rm -f backend-store-down
}

images() {
  "${COMPOSE[@]}" config --images | sort -u
}

case "${1:-}" in
  up) up ;;
  down) down ;;
  store-down-up) store_down_up ;;
  store-down-down) store_down_down ;;
  images) images ;;
  *) echo "usage: $0 {up|down|store-down-up|store-down-down|images}" >&2; exit 2 ;;
esac
