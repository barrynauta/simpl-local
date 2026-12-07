#!/bin/sh
# Generates one nginx server block per agent host from the certificates in /certs.
set -eu
rm -f /etc/nginx/conf.d/default.conf
out=/etc/nginx/conf.d/agents.conf
cat > "$out" <<'EOF'
server {
  listen 127.0.0.1:8080;
  location /healthz { return 200 "ok\n"; }
}
server {
  listen 443 ssl default_server;
  ssl_reject_handshake on;
}
EOF
for crt in /certs/agent-*.example.crt; do
  h=$(basename "$crt" .crt)
  mode=on
  [ "$h" = "agent-untrusted.example" ] && mode=optional
  cat >> "$out" <<EOF
server {
  listen 443 ssl;
  server_name $h;
  ssl_certificate /certs/$h.crt;
  ssl_certificate_key /certs/$h.key;
  ssl_client_certificate /certs/ca.crt;
  ssl_verify_client $mode;
  location / {
    proxy_pass http://agents:8080;
    proxy_http_version 1.1;
    proxy_set_header Host \$host;
  }
}
EOF
done
echo "agents-tls: generated $(grep -c server_name "$out") server blocks"
