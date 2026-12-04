#!/bin/sh
# Writes the runtime configuration of the UI (D68): read at container start, never baked in at build time.
set -eu
esc() { printf '%s' "$1" | sed 's/\\/\\\\/g; s/"/\\"/g'; }
cat > /usr/share/nginx/html/config.js <<JS
window.__ONBOARDING_CONFIG__ = {
  keycloakUrl: "$(esc "${UI_KEYCLOAK_URL}")",
  keycloakRealm: "$(esc "${UI_KEYCLOAK_REALM}")",
  keycloakClientId: "$(esc "${UI_KEYCLOAK_CLIENT_ID}")",
  eidasEnabled: "$(esc "${UI_EIDAS_ENABLED}")"
};
JS
