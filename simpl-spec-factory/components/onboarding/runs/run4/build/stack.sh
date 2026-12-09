#!/usr/bin/env bash
# Onboarding build stack (compose project ob-factory-run4).
#   bash stack.sh up               build and start everything, then set up the realms; waits until healthy
#   bash stack.sh down             stop and remove the stack (data volume kept; add --volumes to drop it)
#   bash stack.sh images           list the images of the stack with their digests
#   bash stack.sh store-down-up    start the extra backend with an unreachable store on port 8399
#   bash stack.sh store-down-down  stop that extra backend
set -euo pipefail
cd "$(dirname "$0")"
export COMPOSE_PROJECT_NAME=ob-factory-run4
DC=(docker compose -f compose.yml)

case "${1:-}" in
  up)
    "${DC[@]}" up -d --build --wait --wait-timeout 600
    # The gateway caches the backend's address. When the backend container was (re)created after the
    # gateway started, restart the gateway so it resolves the new address.
    started() { docker inspect --format '{{.State.StartedAt}}' "$("${DC[@]}" ps -q "$1")"; }
    if [[ "$(started backend)" > "$(started tier1-gateway)" ]]; then
      "${DC[@]}" restart tier1-gateway >/dev/null
    fi
    for _ in $(seq 1 90); do
      ct=$(curl -s -o /dev/null -w '%{content_type}' http://localhost:8396/onboardingManagementApi/v1/participantTypes || true)
      [[ "$ct" == application/json* ]] && break
      sleep 2
    done
    [[ "$ct" == application/json* ]] || { echo "gateway does not reach the backend" >&2; exit 1; }
    python3 iaa/setup-realm.py
    python3 iaa/setup-extra.py
    echo "Stack is up: gateway http://localhost:8396, UI http://localhost:4633"
    ;;
  down)
    shift
    "${DC[@]}" --profile store-down down --remove-orphans "$@"
    ;;
  images)
    "${DC[@]}" --profile store-down config --images | sort -u | while read -r img; do
      digest=$(docker image inspect --format '{{index .RepoDigests 0}}' "$img" 2>/dev/null || echo "$img (local build)")
      echo "$img  $digest"
    done
    echo "Base images of the local builds (pinned by digest):"
    grep -h '^FROM' backend/Dockerfile ui/Dockerfile images/*/Dockerfile | awk '{print "  " $2}' | sort -u
    ;;
  store-down-up)
    "${DC[@]}" --profile store-down up -d --no-deps --wait --wait-timeout 180 backend-store-down
    echo "Store-down backend: http://localhost:8399"
    ;;
  store-down-down)
    "${DC[@]}" --profile store-down rm -sf backend-store-down
    ;;
  *)
    echo "usage: bash stack.sh {up|down|images|store-down-up|store-down-down}" >&2
    exit 2
    ;;
esac
