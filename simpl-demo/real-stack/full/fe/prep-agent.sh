#!/bin/sh
# Front end init, step 2 of 3, for the two front ends of a participant agent (phase 3). Same process step as fe/prep.sh (the chart's process-web-assets,
# users-roles-fe v3.0.4 and authentication-provider-fe v3.0.5 charts/templates/deployment.yaml:63-100), different env.
# Per FE env of the participant agents: provider-iaa-chart v1.9.25 and consumer-iaa-chart v1.9.26
#   charts/templates/applications/_users_roles_fe-application.yaml:17-25 and _authentication_provider_fe-application.yaml:16-24:
#   API_URL=https://participant.be.<tag>.<suffix>, KEYCLOAK_URL=<API_URL>/auth, KEYCLOAK_REALM=participant, KEYCLOAK_CLIENT_ID=frontend-cli.
# Dataspace name: the FE charts' default (values.yaml dataspaceName: SIMPL), the agent charts do not override it. Path: each FE repo's charts/values.yaml:94.
# AGENT is prov or cons (compose env). Port 8443 per D21.
set -e
prep() {  # prep <dir> <path> <dataspace name> <realm>
  dir=/fe/$1; export APP_BASE_PATH_IN=$2 DATASPACE_NAME=$3 KEYCLOAK_REALM=$4
  echo "== $1 path=$2 realm=$4"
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
export API_URL=https://participant.be.$AGENT.simpl.test:8443
export KEYCLOAK_URL=$API_URL/auth
export KEYCLOAK_CLIENT_ID=frontend-cli
export EIDAS_ENABLED=false
export EIDAS_IDP=eidas-demo
export TRANSLATION_ASSETS_URL=
prep users-roles            /users-roles         SIMPL participant
prep authentication-provider /participant-utility SIMPL participant
echo "fe-prep-$AGENT done"
