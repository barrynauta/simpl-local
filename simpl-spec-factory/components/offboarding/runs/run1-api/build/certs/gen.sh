#!/bin/sh
# Test CA and certificates for the agents (E103, E110), generated at stack start; idempotent.
set -eu
OUT=/out
P=${CERT_PASSWORD:-changeit}
mkdir -p "$OUT/stubs/mappings" "$OUT/agents/mappings" "$OUT/untrusted/mappings" "$OUT/stubs/__files" "$OUT/agents/__files" "$OUT/untrusted/__files"
cd "$OUT"
if [ ! -f test-ca.pem ]; then
  openssl req -x509 -newkey rsa:3072 -nodes -keyout test-ca.key -out test-ca.pem -days 825 -subj "/CN=Offboarding Test CA" \
    -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign"
  # agents server certificate
  openssl req -newkey rsa:2048 -nodes -keyout agents.key -out agents.csr -subj "/CN=agent-a.example"
  printf "subjectAltName=DNS:agent-a.example,DNS:agent-b.example,DNS:agent-c.example,DNS:agent-q.example,DNS:agent-r.example,DNS:agent-private.example\nextendedKeyUsage=serverAuth\n" > agents.ext
  openssl x509 -req -in agents.csr -CA test-ca.pem -CAkey test-ca.key -CAcreateserial -out agents.pem -days 825 -extfile agents.ext
  # governance authority client certificate
  openssl req -newkey rsa:2048 -nodes -keyout ga-client.key -out ga-client.csr -subj "/CN=governance-authority.example"
  printf "extendedKeyUsage=clientAuth\n" > ga.ext
  openssl x509 -req -in ga-client.csr -CA test-ca.pem -CAkey test-ca.key -CAcreateserial -out ga-client.pem -days 825 -extfile ga.ext
  # untrusted: self-signed, not from the test CA
  openssl req -x509 -newkey rsa:2048 -nodes -keyout untrusted.key -out untrusted.pem -days 825 -subj "/CN=agent-untrusted.example" \
    -addext "subjectAltName=DNS:agent-untrusted.example"
  openssl pkcs12 -export -nokeys -in test-ca.pem -jdktrust anyExtendedKeyUsage -passout pass:"$P" -out test-ca.p12
  openssl pkcs12 -export -in agents.pem -inkey agents.key -certfile test-ca.pem -name agents -passout pass:"$P" -out agents-server.p12
  openssl pkcs12 -export -in ga-client.pem -inkey ga-client.key -certfile test-ca.pem -name ga -passout pass:"$P" -out ga-client.p12
  openssl pkcs12 -export -in untrusted.pem -inkey untrusted.key -name untrusted -passout pass:"$P" -out untrusted.p12
  rm -f ./*.csr ./*.ext ./*.srl
fi
openssl x509 -in agents.pem -pubkey -noout | openssl pkey -pubin -outform DER > agents-spki.der
python3 -I /opt/certs/gen.py "$OUT"
chmod -R a+rX "$OUT"
chmod 0644 ./*.p12
echo "certificates ready"
