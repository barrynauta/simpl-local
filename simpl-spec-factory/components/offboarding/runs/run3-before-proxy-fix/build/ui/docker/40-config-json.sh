#!/bin/sh
# Writes /config.json from the environment at container start.
set -eu
esc() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }
ISSUER=$(esc "${OFFBOARDING_UI_ISSUER:-http://localhost:8483/realms/simpl}")
CLIENT=$(esc "${OFFBOARDING_UI_CLIENT_ID:-offboarding-ui}")
printf '{"issuer":"%s","clientId":"%s","apiBase":"/v1","idpBase":"/tier1/v2"}\n' "$ISSUER" "$CLIENT" > /usr/share/nginx/html/config.json
echo "40-config-json.sh: wrote /config.json (issuer ${ISSUER}, client ${CLIENT})"
