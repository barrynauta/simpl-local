#!/bin/bash
# on:  run the factory build (run 6) as service onboarding-be (compose override swap/onboarding-swap.yml); SWAP_DB=auth_onboarding_mig for the migrated data
# off: put upstream onboarding-be 3.0.4 back exactly as docker-compose.yml defines it
set -euo pipefail
cd "$(dirname "$0")/.."
BASEFILES=$(grep '^COMPOSE_FILE=' .env | cut -d= -f2)
wait_healthy() { for _ in $(seq 1 90); do [ "$(docker inspect -f '{{.State.Health.Status}}' simpl-full-onboarding-be-1 2>/dev/null)" = healthy ] && return 0; sleep 3; done; echo "onboarding-be not healthy" >&2; return 1; }
case ${1:-} in
  on)  COMPOSE_FILE=$BASEFILES:swap/onboarding-swap.yml docker compose up -d --no-deps --force-recreate onboarding-be ;;
  off) COMPOSE_FILE=$BASEFILES docker compose up -d --no-deps --force-recreate onboarding-be ;;
  *) echo "usage: swap.sh on|off" >&2; exit 2 ;;
esac
wait_healthy
docker inspect -f '{{.Config.Image}} {{.Image}}' simpl-full-onboarding-be-1
