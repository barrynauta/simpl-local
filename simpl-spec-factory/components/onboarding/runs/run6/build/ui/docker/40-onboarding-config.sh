#!/bin/sh
# Writes the runtime configuration of the onboarding UI (decision D68) and the nginx
# server block with a Content-Security-Policy that allows the Keycloak and API origins.
set -eu

HTML_DIR=/usr/share/nginx/html
CONF_DIR=/etc/nginx/conf.d

EIDAS_ENABLED="${EIDAS_ENABLED:-false}"
KEYCLOAK_URL="${KEYCLOAK_URL:-http://localhost:8396/auth}"
KEYCLOAK_REALM="${KEYCLOAK_REALM:-onboarding}"
KEYCLOAK_MANAGEMENT_REALM="${KEYCLOAK_MANAGEMENT_REALM:-authority}"
KEYCLOAK_CLIENT_ID="${KEYCLOAK_CLIENT_ID:-frontend-cli}"
API_URL="${API_URL:-http://localhost:8396}"
# Prefixes may be set to an empty string on purpose (direct backend, eIDAS-off stack): only unset means default.
APPLICANT_API_PREFIX="${APPLICANT_API_PREFIX-/onboardingApplicantApi}"
MANAGEMENT_API_PREFIX="${MANAGEMENT_API_PREFIX-/onboardingManagementApi}"
IDENTITY_API_PREFIX="${IDENTITY_API_PREFIX-/identityApplicantApi}"
SAP_API_PREFIX="${SAP_API_PREFIX-/sapApi}"
REQUEST_TIMEOUT_MS="${REQUEST_TIMEOUT_MS:-30000}"

json_escape() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

origin_of() {
  printf '%s' "$1" | sed -E 's#^([A-Za-z][A-Za-z0-9+.-]*://[^/?#]+).*$#\1#'
}

mkdir -p "$HTML_DIR/assets"
cat > "$HTML_DIR/assets/config.json" <<JSON
{
  "EIDAS_ENABLED": "$(json_escape "$EIDAS_ENABLED")",
  "KEYCLOAK_URL": "$(json_escape "$KEYCLOAK_URL")",
  "KEYCLOAK_REALM": "$(json_escape "$KEYCLOAK_REALM")",
  "KEYCLOAK_MANAGEMENT_REALM": "$(json_escape "$KEYCLOAK_MANAGEMENT_REALM")",
  "KEYCLOAK_CLIENT_ID": "$(json_escape "$KEYCLOAK_CLIENT_ID")",
  "API_URL": "$(json_escape "$API_URL")",
  "APPLICANT_API_PREFIX": "$(json_escape "$APPLICANT_API_PREFIX")",
  "MANAGEMENT_API_PREFIX": "$(json_escape "$MANAGEMENT_API_PREFIX")",
  "IDENTITY_API_PREFIX": "$(json_escape "$IDENTITY_API_PREFIX")",
  "SAP_API_PREFIX": "$(json_escape "$SAP_API_PREFIX")",
  "REQUEST_TIMEOUT_MS": "$(json_escape "$REQUEST_TIMEOUT_MS")"
}
JSON

KC_ORIGIN="$(origin_of "$KEYCLOAK_URL")"
API_ORIGIN="$(origin_of "$API_URL")"
CONNECT_SRC="'self' $KC_ORIGIN $API_ORIGIN ${CSP_EXTRA_CONNECT_SRC:-}"
CSP="default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self' data:; connect-src $CONNECT_SRC; frame-src $KC_ORIGIN; form-action 'self' $KC_ORIGIN; frame-ancestors 'none'; base-uri 'self'; object-src 'none'"
CSP="$(printf '%s' "$CSP" | tr -s ' ' | sed -e 's/ ;/;/g')"

cat > "$CONF_DIR/security-headers.inc" <<NGINX
add_header X-Content-Type-Options "nosniff" always;
add_header X-Frame-Options "DENY" always;
add_header Referrer-Policy "no-referrer" always;
add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;
add_header Content-Security-Policy "$CSP" always;
NGINX

cp /etc/nginx/onboarding/default.conf.template "$CONF_DIR/default.conf"
echo "onboarding-ui: wrote $HTML_DIR/assets/config.json (API_URL=$API_URL, EIDAS_ENABLED=$EIDAS_ENABLED)"
