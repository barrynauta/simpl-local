#!/bin/sh
# One-shot init: test CA, GA client certificate, one server certificate per agent host, nginx configs,
# credentialIds (D119) and the WireMock seed mappings. Volumes: /certs (certs), /seed (WireMock seeds).
set -eu
C=/certs
SEED=/seed
mkdir -p "$C/agents" "$SEED/agents/mappings" "$SEED/stubs/mappings"
HOSTS="agent-default.example agent-private.example"
i=1
while [ $i -le 60 ]; do HOSTS="$HOSTS $(printf 'agent-%02d.example' $i)"; i=$((i+1)); done

mkkey() { openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 -out "$1" 2>/dev/null; }

if [ ! -f "$C/.generated" ]; then
  echo "generating test CA and certificates"
  mkkey "$C/ca.key"
  openssl req -x509 -new -key "$C/ca.key" -sha256 -days 3650 -subj "/CN=Offboarding Test CA" \
    -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign" -out "$C/ca.crt"
  # GA client certificate, key as PKCS#8 PEM (genpkey writes PKCS#8)
  mkkey "$C/ga-client.key"
  openssl req -new -key "$C/ga-client.key" -subj "/CN=ga-client.example" -out /tmp/ga.csr
  printf 'basicConstraints=CA:FALSE\nkeyUsage=digitalSignature\nextendedKeyUsage=clientAuth\nsubjectAltName=DNS:ga-client.example\n' > /tmp/ga.ext
  openssl x509 -req -in /tmp/ga.csr -CA "$C/ca.crt" -CAkey "$C/ca.key" -CAcreateserial -days 3650 -sha256 -extfile /tmp/ga.ext -out "$C/ga-client.crt" 2>/dev/null
  for h in $HOSTS; do
    mkkey "$C/agents/$h.key"
    openssl req -new -key "$C/agents/$h.key" -subj "/CN=$h" -out /tmp/h.csr
    printf 'basicConstraints=CA:FALSE\nkeyUsage=digitalSignature\nextendedKeyUsage=serverAuth\nsubjectAltName=DNS:%s\n' "$h" > /tmp/h.ext
    openssl x509 -req -in /tmp/h.csr -CA "$C/ca.crt" -CAkey "$C/ca.key" -CAcreateserial -days 3650 -sha256 -extfile /tmp/h.ext -out "$C/agents/$h.crt" 2>/dev/null
  done
  # untrusted: self-signed, not from the test CA
  h=agent-untrusted.example
  mkkey "$C/agents/$h.key"
  openssl req -x509 -new -key "$C/agents/$h.key" -sha256 -days 3650 -subj "/CN=$h" -addext "subjectAltName=DNS:$h" -out "$C/agents/$h.crt"
  touch "$C/.generated"
fi
chmod 644 "$C"/*.crt "$C"/*.key "$C"/agents/* 2>/dev/null || true

# credentialIds (D119) for every host, written as a TSV and as WireMock fixture mappings
: > "$C/credential-ids.tsv"
for h in $HOSTS agent-untrusted.example; do
  printf '%s\t%s\n' "$h" "$(python3 /opt/certs/credid.py "$C/agents/$h.crt")" >> "$C/credential-ids.tsv"
done

# nginx configs
python3 - <<'PY'
import csv
hosts=[l.split("\t")[0] for l in open("/certs/credential-ids.tsv").read().split("\n") if l]
def block(h, verify=True):
    return f"""
  server {{
    listen 443 ssl;
    server_name {h};
    ssl_certificate /certs/agents/{h}.crt;
    ssl_certificate_key /certs/agents/{h}.key;
    ssl_client_certificate /certs/ca.crt;
    ssl_verify_client on;
    location / {{
      set $upstream agents;
      proxy_pass http://$upstream:8080;
      proxy_set_header Host $host;
      proxy_set_header X-Forwarded-Proto https;
    }}
  }}"""
def conf(names, extra_default=True):
    return """pid /tmp/nginx.pid;
events {}
http {
  access_log /dev/stdout;
  error_log /dev/stderr warn;
  resolver 127.0.0.11 valid=10s ipv6=off;
  ssl_protocols TLSv1.2 TLSv1.3;
  server {
    listen 443 ssl default_server;
    ssl_reject_handshake on;
  }
  server {
    listen 127.0.0.1:8088;
    location /healthz { return 200 'ok'; }
  }""" + "".join(block(h) for h in names) + "\n}\n"
main=[h for h in hosts if h not in ("agent-private.example","agent-untrusted.example")]
open("/certs/nginx-agents.conf","w").write(conf(main))
open("/certs/nginx-untrusted.conf","w").write(conf(["agent-untrusted.example"]))
open("/certs/nginx-private.conf","w").write(conf(["agent-private.example"]))
PY
python3 /opt/certs/gen_stub_mappings.py "$C/credential-ids.tsv" "$SEED"
echo "certs ready"
