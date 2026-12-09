#!/bin/sh
# Writes the runtime configuration (D68) and the nginx server config from environment variables.
# Runs from the nginx image entrypoint before nginx starts. No proxy: the browser calls the
# gateway (or the backend) directly, so nginx only serves static files.
set -eu

HTML=/usr/share/nginx/html
CONF=/etc/nginx/conf.d/default.conf

# Unset variables get the defaults; an explicitly empty prefix stays empty.
EIDAS_ENABLED="${EIDAS_ENABLED-true}"
KEYCLOAK_URL="${KEYCLOAK_URL-http://localhost:8396/auth}"
KEYCLOAK_REALM="${KEYCLOAK_REALM-onboarding}"
KEYCLOAK_MANAGEMENT_REALM="${KEYCLOAK_MANAGEMENT_REALM-authority}"
KEYCLOAK_CLIENT_ID="${KEYCLOAK_CLIENT_ID-frontend-cli}"
API_URL="${API_URL-http://localhost:8396}"
API_APPLICANT_PREFIX="${API_APPLICANT_PREFIX-/onboardingApplicantApi}"
API_MANAGEMENT_PREFIX="${API_MANAGEMENT_PREFIX-/onboardingManagementApi}"
IDP_API_URL="${IDP_API_URL-http://localhost:8396/identityApplicantApi}"
REQUEST_TIMEOUT_MS="${REQUEST_TIMEOUT_MS-30000}"

# JSON string escaping for backslash, double quote and control characters.
json() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g' -e 's/\t/\\t/g' | tr -d '\r\n'
}

case "$(printf '%s' "$EIDAS_ENABLED" | tr '[:upper:]' '[:lower:]')" in
  true|1|yes) EIDAS_JSON=true ;;
  *) EIDAS_JSON=false ;;
esac

case "$REQUEST_TIMEOUT_MS" in
  ''|*[!0-9]*) REQUEST_TIMEOUT_MS=30000 ;;
esac

cat > "$HTML/runtime-config.json" <<JSON
{
  "eidasEnabled": $EIDAS_JSON,
  "keycloakUrl": "$(json "$KEYCLOAK_URL")",
  "keycloakRealm": "$(json "$KEYCLOAK_REALM")",
  "keycloakManagementRealm": "$(json "$KEYCLOAK_MANAGEMENT_REALM")",
  "keycloakClientId": "$(json "$KEYCLOAK_CLIENT_ID")",
  "apiUrl": "$(json "$API_URL")",
  "apiApplicantPrefix": "$(json "$API_APPLICANT_PREFIX")",
  "apiManagementPrefix": "$(json "$API_MANAGEMENT_PREFIX")",
  "idpApiUrl": "$(json "$IDP_API_URL")",
  "requestTimeoutMs": $REQUEST_TIMEOUT_MS
}
JSON

# scheme://host[:port] of a URL; empty when the value is not an http(s) URL.
origin() {
  printf '%s' "$1" | sed -n -E 's|^(https?://[^/?#[:space:]"]+).*$|\1|p'
}

CONNECT="'self'"
for u in "$API_URL" "$KEYCLOAK_URL" "$IDP_API_URL"; do
  o="$(origin "$u")"
  if [ -n "$o" ]; then
    case " $CONNECT " in
      *" $o "*) ;;
      *) CONNECT="$CONNECT $o" ;;
    esac
  fi
done
KC_ORIGIN="$(origin "$KEYCLOAK_URL")"

CSP="default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data: blob:; font-src 'self' data:; connect-src $CONNECT; frame-src 'none'; frame-ancestors 'none'; object-src 'none'; base-uri 'self'; form-action 'self' $KC_ORIGIN"

cat > "$CONF" <<NGINX
server {
    listen 8080;
    server_name _;
    root $HTML;
    index index.html;
    server_tokens off;

    add_header Content-Security-Policy "$CSP" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-Frame-Options "DENY" always;
    add_header Referrer-Policy "no-referrer" always;

    location = /runtime-config.json {
        add_header Cache-Control "no-store" always;
        add_header Content-Security-Policy "$CSP" always;
        add_header X-Content-Type-Options "nosniff" always;
        add_header X-Frame-Options "DENY" always;
        add_header Referrer-Policy "no-referrer" always;
        try_files \$uri =404;
    }

    location = /index.html {
        add_header Cache-Control "no-cache" always;
        add_header Content-Security-Policy "$CSP" always;
        add_header X-Content-Type-Options "nosniff" always;
        add_header X-Frame-Options "DENY" always;
        add_header Referrer-Policy "no-referrer" always;
    }

    location / {
        try_files \$uri \$uri/ /index.html;
    }
}
NGINX

echo "onboarding-ui: runtime-config.json written (api $API_URL, keycloak $KEYCLOAK_URL, eidas $EIDAS_JSON)"
