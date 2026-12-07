#!/bin/sh
# Runs before nginx starts (official image runs /docker-entrypoint.d/*.sh).
# Writes /config.json and the nginx server block from environment variables.
set -eu

esc() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }

KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8483}"
KEYCLOAK_REALM="${KEYCLOAK_REALM:-simpl}"
KEYCLOAK_CLIENT_ID="${KEYCLOAK_CLIENT_ID:-offboarding-ui}"
API_BASE="${API_BASE:-/v1}"
IDP_BASE="${IDP_BASE:-/tier1/v2}"
export KEYCLOAK_URL

printf '{"keycloakUrl":"%s","realm":"%s","clientId":"%s","apiBase":"%s","idpBase":"%s"}\n' \
  "$(esc "$KEYCLOAK_URL")" "$(esc "$KEYCLOAK_REALM")" "$(esc "$KEYCLOAK_CLIENT_ID")" "$(esc "$API_BASE")" "$(esc "$IDP_BASE")" \
  > /usr/share/nginx/html/config.json

envsubst '${KEYCLOAK_URL}' < /etc/nginx/offb/default.conf.template > /etc/nginx/conf.d/default.conf
