#!/usr/bin/env bash
# Starts and stops the Schema Manager stack (compose project sm-factory-run2).
#   bash stack.sh up               build and start everything, wait for health, run the UI e2e checks
#   bash stack.sh down             stop and remove the stack (keeps the store volume)
#   bash stack.sh images           list the images of the stack, one per line
#   bash stack.sh store-down-up    start the backend with an unreachable store on port 8299
#   bash stack.sh store-down-down  stop that backend
#   bash stack.sh backup [file]    write all store data (N-Quads) to a file, default backups/schemas-<time>.nq
#   bash stack.sh restore <file>   replace all store data with the file content
set -euo pipefail
cd "$(dirname "$0")"
COMPOSE=(docker compose -f docker-compose.yml -p sm-factory-run2)

case "${1:-}" in
  up)
    "${COMPOSE[@]}" up -d --build --wait --wait-timeout 600
    echo "Stack is up: API http://localhost:8296/v1, UI http://localhost:4533, Keycloak http://localhost:8293, Mailpit http://localhost:8295"
    if command -v node >/dev/null 2>&1 && [ -f schema-manager-fe/e2e/e2e.mjs ]; then
      echo "Running UI e2e checks of the error paths"
      BASE_URL=http://localhost:4533 node schema-manager-fe/e2e/e2e.mjs
    fi
    ;;
  down)
    "${COMPOSE[@]}" --profile store-down down --remove-orphans
    ;;
  images)
    # One image per line (third-party images with their pinned digest), nothing else.
    "${COMPOSE[@]}" --profile store-down config --images | sort -u
    ;;
  store-down-up)
    "${COMPOSE[@]}" build schema-manager-be
    "${COMPOSE[@]}" --profile store-down up -d --no-deps --wait --wait-timeout 300 schema-manager-be-store-down
    echo "Backend with the store down: http://localhost:8299/v1"
    ;;
  store-down-down)
    "${COMPOSE[@]}" --profile store-down rm -s -f schema-manager-be-store-down
    ;;
  backup)
    mkdir -p backups
    file=${2:-backups/schemas-$(date -u +%Y%m%dT%H%M%SZ).nq}
    "${COMPOSE[@]}" exec -T fuseki wget -q -O - --header="Accept: application/n-quads" http://127.0.0.1:3030/schemas > "$file"
    echo "Backup written: $file ($(wc -l < "$file" | tr -d ' ') quads)"
    ;;
  restore)
    file=${2:?Usage: bash stack.sh restore <file>}
    [ -s "$file" ] || { echo "No such backup file: $file" >&2; exit 1; }
    "${COMPOSE[@]}" exec -T fuseki wget -q -O /dev/null --post-data="update=DROP ALL" http://127.0.0.1:3030/schemas/update
    "${COMPOSE[@]}" exec -T fuseki sh -c 'cat > /tmp/restore.nq && wget -q -O - --header="Content-Type: application/n-quads" --post-file=/tmp/restore.nq http://127.0.0.1:3030/schemas && rm -f /tmp/restore.nq' < "$file"
    echo
    echo "Restored from $file"
    ;;
  *)
    echo "Usage: bash stack.sh up|down|images|store-down-up|store-down-down|backup [file]|restore <file>" >&2
    exit 2
    ;;
esac
