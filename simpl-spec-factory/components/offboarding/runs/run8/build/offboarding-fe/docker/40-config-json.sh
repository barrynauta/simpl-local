#!/bin/sh
# Writes the runtime configuration the app reads at start (/config.json) from the environment.
set -eu

json_escape() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

target=/usr/share/nginx/html/config.json
cat > "$target" <<JSON
{
  "keycloakUrl": "$(json_escape "${KEYCLOAK_URL:-http://localhost:8483}")",
  "realm": "$(json_escape "${KEYCLOAK_REALM:-simpl}")",
  "clientId": "$(json_escape "${KEYCLOAK_CLIENT_ID:-offboarding-ui}")",
  "apiBase": "$(json_escape "${API_BASE:-/v1}")",
  "idpBase": "$(json_escape "${IDP_BASE:-/tier1/v2}")"
}
JSON
echo "40-config-json.sh: wrote $target"
