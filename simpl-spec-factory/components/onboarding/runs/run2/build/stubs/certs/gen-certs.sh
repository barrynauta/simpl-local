#!/usr/bin/env bash
# Generates the TEST-ONLY key material of the stack (decisions D60 and D69).
# Run once; the outputs are committed so `stack.sh up` needs no manual step.
#  - test-ca:        root CA the backend trusts for https to the stubs (D60)
#  - localhost:      TLS certificate of the WireMock https listener (8443), issued by test-ca
#  - eidas-tl-ca:    the trust anchor of the eIDAS test trust list (D69)
#  - eidas-signer:   the Tier 1 signing certificate of the eIDAS test documents, issued by eidas-tl-ca
# None of this is a secret: it protects nothing outside the local test stack.
set -euo pipefail
cd "$(dirname "$0")"
PW=changeit
DAYS=3650

openssl req -x509 -newkey rsa:3072 -nodes -keyout test-ca.key -out test-ca.pem -days $DAYS \
  -subj "/CN=Onboarding Test CA/O=Spec Factory Test" \
  -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign"

openssl req -newkey rsa:2048 -nodes -keyout localhost.key -out localhost.csr -subj "/CN=localhost"
cat > localhost.ext <<EOF
basicConstraints=CA:FALSE
keyUsage=critical,digitalSignature,keyEncipherment
extendedKeyUsage=serverAuth
subjectAltName=DNS:localhost,IP:127.0.0.1
EOF
openssl x509 -req -in localhost.csr -CA test-ca.pem -CAkey test-ca.key -CAcreateserial -out localhost.pem -days $DAYS -extfile localhost.ext
openssl pkcs12 -export -inkey localhost.key -in localhost.pem -certfile test-ca.pem -name localhost \
  -out wiremock-keystore.p12 -passout pass:$PW

rm -f truststore.p12
keytool -importcert -noprompt -alias onboarding-test-ca -file test-ca.pem -keystore truststore.p12 \
  -storetype PKCS12 -storepass $PW

openssl req -x509 -newkey rsa:3072 -nodes -keyout eidas-tl-ca.key -out eidas-tl-ca.pem -days $DAYS \
  -subj "/CN=eIDAS Test Trust List Anchor/O=Spec Factory Test/C=BE" \
  -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign"
openssl req -newkey rsa:2048 -nodes -keyout eidas-signer.key -out eidas-signer.csr \
  -subj "/CN=Tier 1 eIDAS Test Signer/O=Spec Factory Test/C=BE"
cat > eidas-signer.ext <<EOF
basicConstraints=CA:FALSE
keyUsage=critical,digitalSignature,nonRepudiation
EOF
openssl x509 -req -in eidas-signer.csr -CA eidas-tl-ca.pem -CAkey eidas-tl-ca.key -CAcreateserial \
  -out eidas-signer.pem -days $DAYS -extfile eidas-signer.ext
openssl pkcs12 -export -inkey eidas-signer.key -in eidas-signer.pem -certfile eidas-tl-ca.pem -name signer \
  -out eidas-signer.p12 -passout pass:$PW

# The CA private keys are not needed after issuing; remove them.
rm -f test-ca.key eidas-tl-ca.key *.csr *.ext *.srl
echo "done"

# Loose private keys are not needed at run time (the PKCS12 files carry them); remove them so no key file lies around.
rm -f ./*.key ./*.csr ./*.srl ./*.ext
