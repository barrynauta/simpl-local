#!/bin/sh
# Generates the test PKI and agent fixtures into /certs, only once (ca.crt is written last).
set -eu
if [ -f /certs/ca.crt ]; then
  echo "certgen: /certs/ca.crt exists, nothing to do"
  exit 0
fi
W=$(mktemp -d)
cd "$W"
EC="-algorithm EC -pkeyopt ec_paramgen_curve:P-256"

mkca() { # name
  openssl genpkey $EC -out "$1.key"
  openssl req -x509 -new -key "$1.key" -sha256 -days 3650 -subj "/CN=$2" \
    -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign" -out "$1.crt"
}

issue() { # name cn eku san ca
  openssl genpkey $EC -out "$1.key"
  openssl req -new -key "$1.key" -subj "/CN=$2" -out "$1.csr"
  {
    echo "basicConstraints=CA:FALSE"
    echo "keyUsage=digitalSignature"
    echo "extendedKeyUsage=$3"
    if [ -n "$4" ]; then echo "subjectAltName=DNS:$4"; fi
  } > "$1.ext"
  openssl x509 -req -in "$1.csr" -CA "$5.crt" -CAkey "$5.key" -CAcreateserial -days 3650 -sha256 \
    -extfile "$1.ext" -out "$1.crt" 2>/dev/null
}

mkca ca "Offboarding Test CA"
mkca untrusted-ca "Untrusted Test CA"
issue ga-client ga.example clientAuth "" ca

HOSTS="agent-default.example"
i=1
while [ $i -le 60 ]; do
  HOSTS="$HOSTS $(printf 'agent-%02d.example' $i)"
  i=$((i + 1))
done
for h in $HOSTS; do issue "$h" "$h" serverAuth "$h" ca; done
issue agent-untrusted.example agent-untrusted.example serverAuth agent-untrusted.example untrusted-ca

python3 -I /opt/certgen/gen.py "$W" $HOSTS

mkdir -p /certs
for f in *.crt *.key; do
  [ "$f" = "ca.crt" ] && continue
  [ "$f" = "untrusted-ca.key" ] && continue
  cp "$f" "/certs/$f"
done
cp credential-ids.json /certs/credential-ids.json
cp -R wiremock-agents /certs/wiremock-agents
chmod -R a+rX /certs
chmod 644 /certs/*.key
cp ca.crt /certs/ca.crt
chmod 644 /certs/ca.crt
chmod 755 /certs
echo "certgen: done"
