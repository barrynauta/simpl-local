#!/bin/sh
# Writes the runtime configuration of the UI (decision D68) and the nginx site from the environment, then starts nginx.
set -eu

: "${API_UPSTREAM:=http://backend:8080}"
: "${KEYCLOAK_URL:=http://localhost:8393}"
: "${KEYCLOAK_REALM:=simpl}"
: "${KEYCLOAK_CLIENT_ID:=onboarding-fe}"
: "${ONBOARDING_EIDAS_ENABLED:=true}"
: "${IDENTITY_ATTRIBUTES_UPSTREAM:=}"

json_string() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

case "$(printf '%s' "$ONBOARDING_EIDAS_ENABLED" | tr '[:upper:]' '[:lower:]')" in
  true|1|yes) EIDAS=true ;;
  *) EIDAS=false ;;
esac

CATALOGUE_URL=""
if [ -n "$IDENTITY_ATTRIBUTES_UPSTREAM" ]; then
  CATALOGUE_URL="/catalogue/identityAttributes"
fi

cat > /usr/share/nginx/html/config.json <<JSON
{
  "keycloakUrl": "$(json_string "$KEYCLOAK_URL")",
  "keycloakRealm": "$(json_string "$KEYCLOAK_REALM")",
  "keycloakClientId": "$(json_string "$KEYCLOAK_CLIENT_ID")",
  "eidasEnabled": $EIDAS,
  "apiBaseUrl": "",
  "identityAttributesUrl": "$CATALOGUE_URL"
}
JSON

mkdir -p /tmp/nginx
# Resolve the upstream names per request through the container DNS, so a restarted backend is found again.
RESOLVER="$(awk '/^nameserver/ { print $2; exit }' /etc/resolv.conf 2>/dev/null || true)"
: "${RESOLVER:=127.0.0.11}"
case "$RESOLVER" in *:*) RESOLVER="[$RESOLVER]" ;; esac
CATALOGUE_BLOCK=""
if [ -n "$IDENTITY_ATTRIBUTES_UPSTREAM" ]; then
  CATALOGUE_BLOCK="location = /catalogue/identityAttributes {
        limit_except GET { deny all; }
        proxy_set_header Authorization \"\";
        set \$catalogue_upstream $IDENTITY_ATTRIBUTES_UPSTREAM;
        proxy_pass \$catalogue_upstream;
    }"
fi

CSP="default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self' data:; connect-src 'self' $KEYCLOAK_URL; frame-src $KEYCLOAK_URL; form-action 'self' $KEYCLOAK_URL; frame-ancestors 'none'; base-uri 'self'; object-src 'none'"

cat > /tmp/nginx/site.conf <<CONF
server {
    listen 8080;
    server_name _;
    root /usr/share/nginx/html;
    client_max_body_size 16m;
    resolver $RESOLVER valid=10s ipv6=off;
    set \$api_upstream $API_UPSTREAM;

    add_header X-Content-Type-Options "nosniff" always;
    add_header X-Frame-Options "DENY" always;
    add_header Referrer-Policy "no-referrer" always;
    add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;
    add_header Content-Security-Policy "$CSP" always;

    location = /healthz {
        access_log off;
        default_type text/plain;
        return 200 "ok\n";
    }

    location /v1/ {
        proxy_pass \$api_upstream;
        proxy_set_header Host \$host;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_read_timeout 60s;
    }

    location /tier1/ {
        proxy_pass \$api_upstream;
        proxy_set_header Host \$host;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_read_timeout 60s;
    }

    $CATALOGUE_BLOCK

    location = /config.json {
        add_header Cache-Control "no-store" always;
        add_header X-Content-Type-Options "nosniff" always;
        try_files /config.json =404;
    }

    location /assets/ {
        add_header Cache-Control "public, max-age=31536000, immutable" always;
        add_header X-Content-Type-Options "nosniff" always;
        try_files \$uri =404;
    }

    location / {
        add_header Cache-Control "no-cache" always;
        add_header X-Content-Type-Options "nosniff" always;
        add_header X-Frame-Options "DENY" always;
        add_header Referrer-Policy "no-referrer" always;
        add_header Content-Security-Policy "$CSP" always;
        try_files \$uri \$uri/ /index.html;
    }
}
CONF

exec nginx -c /etc/nginx/nginx.conf -g 'daemon off;'
