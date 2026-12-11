#!/bin/sh
# Writes /config.json for the application from the environment (defaults: the decided stack values).
set -eu
cat > /usr/share/nginx/html/config.json <<EOF
{
  "issuer": "${KEYCLOAK_URL:-http://localhost:8483}",
  "realm": "${KEYCLOAK_REALM:-simpl}",
  "clientId": "${KEYCLOAK_CLIENT_ID:-offboarding-ui}",
  "apiBase": "${API_BASE:-/v1}",
  "idpBase": "${IDP_BASE:-/tier1/v2}"
}
EOF
echo "40-config-json.sh: wrote /usr/share/nginx/html/config.json"
