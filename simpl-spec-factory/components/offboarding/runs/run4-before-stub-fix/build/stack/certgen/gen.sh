#!/bin/sh
# Generates the test CA, the agent server certificates, the governance authority client certificate, the untrusted
# certificate, the agents nginx configuration, the credentialId fixtures (D119) and the stub mappings that need the
# credentialId of agent-default.example. Runs once per stack start; keeps existing material (idempotent).
set -eu
OUT=/out
mkdir -p "$OUT/agents" "$OUT/nginx" "$OUT/agents-wm/mappings" "$OUT/stubs-wm/mappings"
cp /seed/stubs/*.json "$OUT/stubs-wm/mappings/"
cd "$OUT"

if [ ! -f ca.crt ]; then
  openssl req -x509 -newkey rsa:2048 -nodes -days 365 -subj "/CN=Offboarding Test CA" \
    -keyout ca.key -out ca.crt -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign"
fi

issue() { # name, file prefix, extended key usage
  if [ ! -f "$2.crt" ]; then
    openssl req -newkey rsa:2048 -nodes -subj "/CN=$1" -keyout "$2.key" -out "$2.csr"
    printf "subjectAltName=DNS:%s\nextendedKeyUsage=%s\nbasicConstraints=CA:FALSE\n" "$1" "$3" > "$2.ext"
    openssl x509 -req -in "$2.csr" -CA ca.crt -CAkey ca.key -CAcreateserial -days 365 -extfile "$2.ext" -out "$2.crt"
    rm -f "$2.csr" "$2.ext"
  fi
}

HOSTS="agent-default.example"
i=1
while [ $i -le 60 ]; do HOSTS="$HOSTS $(printf 'agent-%02d.example' $i)"; i=$((i + 1)); done

for h in $HOSTS; do issue "$h" "agents/$h" serverAuth; done
issue "offboarding-be.ga.example" ga-client clientAuth

if [ ! -f untrusted.crt ]; then
  openssl req -x509 -newkey rsa:2048 -nodes -days 365 -subj "/CN=agent-untrusted.example" \
    -addext "subjectAltName=DNS:agent-untrusted.example,DNS:agent-private.example" -keyout untrusted.key -out untrusted.crt
fi

# nginx: one server block per host (SNI), client certificate from the test CA required, upstream re-resolved (E119).
{
  echo "resolver 127.0.0.11 valid=10s ipv6=off;"
  for h in $HOSTS; do
    cat <<EOF
server {
  listen 443 ssl;
  server_name $h;
  ssl_certificate /certs/agents/$h.crt;
  ssl_certificate_key /certs/agents/$h.key;
  ssl_client_certificate /certs/ca.crt;
  ssl_verify_client on;
  location / {
    set \$upstream agents;
    proxy_pass http://\$upstream:8080;
    proxy_set_header Host \$host;
    proxy_connect_timeout 5s;
    proxy_read_timeout 70s;
  }
}
EOF
  done
} > nginx/agents.conf

# credentialId fixtures and the agent-default default answer (E112).
python3 /gen/fixtures.py "$OUT" $HOSTS
chmod -R a+rX "$OUT"
chmod 644 ga-client.key agents/*.key untrusted.key
echo "certgen done"
