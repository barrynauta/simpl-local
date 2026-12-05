#!/bin/sh
# Writes the runtime configuration of the UI at container start (E109).
set -eu
mkdir -p /tmp/ui-config
cat > /tmp/ui-config/config.json <<JSON
{"issuer":"${OIDC_ISSUER}","clientId":"${OIDC_CLIENT_ID}","apiBase":"${UI_API_BASE:-/v1}","idpBase":"${UI_IDP_BASE:-/tier1/v2}"}
JSON
