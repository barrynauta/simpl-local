#!/usr/bin/env bash
# Starts and stops the local stack of the Offboarding service (build profile of run 8).
#   bash stack.sh up | down | images | store-down-up | store-down-down
# Secrets are generated at the first start and kept only in the environment of the running containers;
# later calls read them back from there. Nothing secret is written to a file or an image.
set -euo pipefail
cd "$(dirname "$0")"
PROJECT=offb-factory-run8
COMPOSE=(docker compose -f stack/docker-compose.yml -p "$PROJECT")
SECRETS=(POSTGRES_PASSWORD OFFBOARDING_DB_PASSWORD OFFBOARDING_DB_OWNER_PASSWORD OFFBOARDING_DB_RETENTION_PASSWORD
  OFFBOARDING_CLIENT_SECRET KEYCLOAK_ADMIN_PASSWORD)

random_secret() { python3 -c 'import secrets; print(secrets.token_hex(24))'; }

from_container() {
  local container=$1 name=$2
  docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' "$container" 2>/dev/null \
    | sed -n "s/^$name=//p" | head -n 1 || true
}

load_secrets() {
  local name value
  for name in "${SECRETS[@]}"; do
    if [ -n "${!name:-}" ]; then continue; fi
    value=""
    case "$name" in
      KEYCLOAK_ADMIN_PASSWORD) value=$(from_container "$PROJECT-keycloak-1" KC_BOOTSTRAP_ADMIN_PASSWORD) ;;
      OFFBOARDING_CLIENT_SECRET) value=$(from_container "$PROJECT-keycloak-1" "$name") ;;
      *) value=$(from_container "$PROJECT-postgres-1" "$name") ;;
    esac
    if [ -z "$value" ]; then
      if docker volume inspect "${PROJECT}_pgdata" >/dev/null 2>&1 && [ "$name" != KEYCLOAK_ADMIN_PASSWORD ] \
        && [ "$name" != OFFBOARDING_CLIENT_SECRET ]; then
        echo "The database volume exists but its secrets are unknown; run 'bash stack.sh down' first." >&2
        exit 1
      fi
      value=$(random_secret)
    fi
    export "$name=$value"
  done
}

build_jar() {
  local jar=offboarding-be/target/offboarding-be.jar
  if [ ! -f "$jar" ] || [ -n "$(find offboarding-be/src offboarding-be/pom.xml -newer "$jar" -type f -print -quit)" ]; then
    (cd offboarding-be && { mvn -q -o -DskipTests -Djacoco.skip=true -Dpit.skip=true package \
      || mvn -q -DskipTests -Djacoco.skip=true -Dpit.skip=true package; })
  fi
}

case "${1:-}" in
  up)
    load_secrets
    build_jar
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 420 \
      certs postgres kafka keycloak stubs agents agents-tls agents-untrusted backend backend-short ui
    echo "Stack is up: API http://localhost:8486/v1, management http://localhost:8487, UI http://localhost:4733"
    ;;
  down)
    for name in "${SECRETS[@]}"; do export "$name=${!name:-unused}"; done
    "${COMPOSE[@]}" --profile store-down down -v --remove-orphans
    ;;
  images)
    for name in "${SECRETS[@]}"; do export "$name=${!name:-unused}"; done
    "${COMPOSE[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    load_secrets
    build_jar
    "${COMPOSE[@]}" --profile store-down up -d --build --wait --wait-timeout 180 --no-deps backend-store-down
    echo "Backend with an unreachable store: http://localhost:8489/v1"
    ;;
  store-down-down)
    for name in "${SECRETS[@]}"; do export "$name=${!name:-unused}"; done
    "${COMPOSE[@]}" --profile store-down rm -sf backend-store-down
    ;;
  *)
    echo "usage: bash stack.sh up|down|images|store-down-up|store-down-down" >&2
    exit 2
    ;;
esac
