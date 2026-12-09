#!/bin/sh
# Front end init, steps 2 of 3 (plan 2.7, deviation D9). One run prepares all five authority front ends.
# Step 1 (copy-web-content, copy-nginx-template) is done by the <fe>-copy one-shots in docker-compose.yml, which run in the FE image itself.
# Step 3 is the FE container (the image's own nginx, our rendered nginx.conf mounted over /etc/nginx/nginx.conf).
# This is the chart's "process-web-assets" init container, copied line for line, run once per FE:
#   governance/participant-management/onboarding/onboarding/onboarding-fe v3.0.5 charts/templates/deployment.yaml:63-100
#   (identical in users-roles-fe v3.0.4, identity-provider-fe v3.0.8, authentication-provider-fe v3.0.5, security-attribute-provider-fe v3.0.2, same lines)
# Differences: no `apk add` (nginx:1.31-alpine already has envsubst and find, checked 8 Dec 2026), and the env comes from compose.
# Per FE env (authority-iaa-chart v1.9.25 charts/templates/application.yaml:457-598): API_URL, KEYCLOAK_URL, KEYCLOAK_REALM, KEYCLOAK_CLIENT_ID, EIDAS_ENABLED, EIDAS_IDP
set -e

prep() {  # prep <dir> <path> <dataspace name> <realm> <eidas idp or empty>
  dir=/fe/$1; export APP_BASE_PATH_IN=$2 DATASPACE_NAME=$3 KEYCLOAK_REALM=$4
  echo "== $1 path=$2 realm=$4"
  # the volumes are mounted as /fe/<dir>/web and /fe/<dir>/cfg; the chart mounts them at /usr/share/nginx/html and /config
  update_all_language_files() {
    find "$dir/web/" -type f -path "*/assets/*" -name "*.json" | while read line; do
      envsubst '$DATASPACE_NAME' < "$line" > /tmp/langf
      cat /tmp/langf > "$line"
    done
  }
  export THE_APP="${APPLICATION:-/auth}"
  export APP_BASE_PATH="${APP_BASE_PATH_IN:-$THE_APP}"
  envsubst < "$dir/web/assets/env.template.js" > "$dir/web/assets/env.js"
  update_all_language_files
  sed '/<base/{s!href="[^"]*"!href="'"$APP_BASE_PATH"'/\"!;s!//!/!}' "$dir/web/index.html" > /tmp/index.html
  cat /tmp/index.html > "$dir/web/index.html"
  envsubst '$THE_APP $APP_BASE_PATH' < "$dir/cfg/nginx.conf.template" > "$dir/cfg/nginx.conf"
  echo "   env.js:"; grep -c . "$dir/web/assets/env.js"; grep "<base" "$dir/web/index.html" | head -1
}

# common env, the same for the five authority front ends (plan 2.7; port 8443 per D21)
export API_URL=https://authority.be.auth.simpl.test:8443
export KEYCLOAK_URL=https://authority.be.auth.simpl.test:8443/auth
export KEYCLOAK_CLIENT_ID=frontend-cli
export EIDAS_ENABLED=false
export EIDAS_IDP=eidas-demo
export TRANSLATION_ASSETS_URL=

# dir, path ("path" in each repo's charts/values.yaml:94), dataspaceName (values.yaml:11), realm (application.yaml)
prep onboarding         /onboarding         Simpl onboarding
prep users-roles        /users-roles        SIMPL authority
prep identity-provider  /identity-provider  SIMPL authority
prep authentication-provider /participant-utility SIMPL authority
prep sap                /sap                SIMPL authority
echo "fe-prep done"
