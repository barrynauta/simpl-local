#!/bin/sh
# Writes the runtime configuration of the UI from the environment (read by the app at start).
set -eu
json_escape() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }
mkdir -p /tmp/ui-config
ISSUER=$(json_escape "${UI_ISSUER:-http://localhost:8483/realms/simpl}")
CLIENT_ID=$(json_escape "${UI_CLIENT_ID:-offboarding-ui}")
API_BASE=$(json_escape "${UI_API_BASE:-/v1}")
IDP_BASE=$(json_escape "${UI_IDP_BASE:-/tier1/v2}")
printf '{"issuer": "%s", "clientId": "%s", "apiBase": "%s", "idpBase": "%s"}\n' \
  "$ISSUER" "$CLIENT_ID" "$API_BASE" "$IDP_BASE" > /tmp/ui-config/config.json
echo "ui config: $(cat /tmp/ui-config/config.json)"
