#!/usr/bin/env bash
# Generates the test PKI of the stack (D60, D69). Test material only, never for production.
set -euo pipefail
cd "$(dirname "$0")/../stack"
days=3650
# Test CA that the backend trusts for the https validation stub (D60).
openssl req -x509 -newkey rsa:3072 -nodes -keyout tls/test-ca.key -out tls/test-ca.pem -days $days \
  -subj "/CN=Onboarding Test CA/O=Simpl Onboarding Test" \
  -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign" 2>/dev/null
# Server certificate for localhost, used by the WireMock https listener on 8443.
openssl req -newkey rsa:2048 -nodes -keyout tls/localhost.key -out tls/localhost.csr \
  -subj "/CN=localhost" 2>/dev/null
printf "subjectAltName=DNS:localhost,IP:127.0.0.1\nextendedKeyUsage=serverAuth\nkeyUsage=critical,digitalSignature,keyEncipherment\n" > tls/localhost.ext
openssl x509 -req -in tls/localhost.csr -CA tls/test-ca.pem -CAkey tls/test-ca.key -CAcreateserial \
  -out tls/localhost.pem -days $days -extfile tls/localhost.ext 2>/dev/null
openssl pkcs12 -export -inkey tls/localhost.key -in tls/localhost.pem -certfile tls/test-ca.pem \
  -name localhost -out tls/localhost.p12 -passout pass:changeit
# eIDAS test signer; its certificate is the test trust list (D69).
openssl req -x509 -newkey rsa:3072 -nodes -keyout eidas/eidas-signer.key -out eidas/trust-list.pem -days $days \
  -subj "/CN=Onboarding Test eIDAS Node/O=Simpl Onboarding Test/C=EU" \
  -addext "keyUsage=critical,digitalSignature,nonRepudiation" 2>/dev/null
openssl pkcs12 -export -inkey eidas/eidas-signer.key -in eidas/trust-list.pem -name eidas \
  -out eidas/eidas-signer.p12 -passout pass:changeit
rm -f tls/localhost.csr tls/localhost.ext tls/test-ca.srl
chmod 644 tls/* eidas/*

rm -f tls/test-ca.key tls/localhost.key eidas/eidas-signer.key
echo "test PKI written"
