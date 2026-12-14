#!/bin/sh
# Writes /config.json for the Onboarding UI from environment variables (D68).
# Runs from the nginx entrypoint before nginx starts. Never writes test settings.
set -eu

target_dir="${CONFIG_DIR:-/tmp/onboarding-ui}"
target="${target_dir}/config.json"

# JSON string escaping for backslash and double quote; control characters are removed.
json_string() {
  printf '%s' "$1" | tr -d '\000-\037' | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

bool_value() {
  case "$(printf '%s' "$1" | tr '[:upper:]' '[:lower:]')" in
    true | 1 | yes) printf 'true' ;;
    *) printf 'false' ;;
  esac
}

int_value() {
  case "$1" in
    '' | *[!0-9]*) printf '%s' "$2" ;;
    *) printf '%s' "$1" ;;
  esac
}

mkdir -p "$target_dir"
tmp="${target}.tmp"
cat > "$tmp" <<JSON
{
  "eidasEnabled": $(bool_value "${EIDAS_ENABLED:-false}"),
  "keycloakUrl": "$(json_string "${KEYCLOAK_URL:-http://localhost:8396/auth}")",
  "applicantRealm": "$(json_string "${KEYCLOAK_REALM:-onboarding}")",
  "managementRealm": "$(json_string "${KEYCLOAK_MANAGEMENT_REALM:-authority}")",
  "keycloakClientId": "$(json_string "${KEYCLOAK_CLIENT_ID:-frontend-cli}")",
  "applicantApiUrl": "$(json_string "${API_URL:-http://localhost:8396/onboardingApplicantApi}")",
  "managementApiUrl": "$(json_string "${MANAGEMENT_API_URL:-http://localhost:8396/onboardingManagementApi}")",
  "idpApiUrl": "$(json_string "${IDP_API_URL:-http://localhost:8396/identityApplicantApi}")",
  "sapApiUrl": "$(json_string "${SAP_API_URL:-http://localhost:8396/sapApi}")",
  "uiBaseUrl": "$(json_string "${UI_BASE_URL:-http://localhost:4633}")",
  "requestTimeoutMs": $(int_value "${REQUEST_TIMEOUT_MS:-30000}" 30000)
}
JSON
mv "$tmp" "$target"
echo "onboarding-ui: wrote ${target}"
