#!/bin/sh
# Local CA and one server certificate for the reverse proxy, plus a JVM truststore (JDK cacerts + the CA).
# Plan FULL-STACK-PLAN.md section 2.1: a wildcard is not enough (names go three labels deep), so the SAN list is explicit.
# Runs inside eclipse-temurin:21-jre (openssl and keytool present). Idempotent: does nothing when the files exist.
# Tier 2 hosts (tls.*) are NOT in this certificate: the Tier 2 gateways terminate TLS themselves (plan 2.1).
set -eu
OUT=/out
cd "$OUT"
if [ -f ca.crt ] && [ -f server.crt ] && [ -f cacerts ]; then echo "certgen: already done"; exit 0; fi
D=simpl.test
NAMES="
authority.be.auth.$D authority.fe.auth.$D simpl.auth.$D schema-manager-fe.auth.$D schema-manager-be.auth.$D vocabulary-manager.auth.$D
participant.be.prov.$D participant.fe.prov.$D simpl.prov.$D catalogue-ui.prov.$D sd-ui.prov.$D files.prov.$D
participant.be.cons.$D participant.fe.cons.$D simpl.cons.$D catalogue-ui.cons.$D
mailpit.$D offboarding.$D offboarding-ui.$D
"
# No localhost and no IP in the SAN (phase 2, task 1): the CA is name-constrained to simpl.test, and no client reaches the proxy as
# localhost over TLS (host-side calls use --resolve simpl.test names, debug ports are plain http). A localhost name would need a wider CA.
SAN=""
for n in $NAMES; do SAN="${SAN:+$SAN,}DNS:$n"; done

openssl genrsa -out ca.key 4096 2>/dev/null
openssl req -x509 -new -key ca.key -sha256 -days 3650 -subj "/CN=Simpl Full Local CA/O=simpl-full local" \
  -addext "basicConstraints=critical,CA:TRUE" -addext "keyUsage=critical,keyCertSign,cRLSign" \
  -addext "nameConstraints=critical,permitted;DNS:simpl.test,permitted;DNS:.simpl.test,permitted;email:simpl.test,excluded;IP:0.0.0.0/0.0.0.0,excluded;IP:0:0:0:0:0:0:0:0/0:0:0:0:0:0:0:0" \
  -out ca.crt
# nameConstraints (RFC 5280 4.2.1.10, critical): the CA can only vouch for simpl.test and its subdomains (both forms, as openssl treats the
# leading dot as "subdomains only"), mail addresses at simpl.test, and no IP address at all. Barry trusts this CA in his keychain (BARRY-SUDO-STEPS.md).
openssl genrsa -out server.key 2048 2>/dev/null
openssl req -new -key server.key -subj "/CN=authority.be.auth.$D/O=simpl-full local" -out server.csr
printf "subjectAltName=%s\nbasicConstraints=CA:FALSE\nkeyUsage=digitalSignature,keyEncipherment\nextendedKeyUsage=serverAuth\n" "$SAN" > ext.cnf
openssl x509 -req -in server.csr -CA ca.crt -CAkey ca.key -CAcreateserial -days 825 -sha256 -extfile ext.cnf -out server.crt 2>/dev/null
rm -f server.csr ext.cnf ca.srl

# JVM truststore: copy of the JDK cacerts plus the local CA (plan 2.1)
cp /opt/java/openjdk/lib/security/cacerts cacerts
chmod u+w cacerts
keytool -importcert -noprompt -alias simpl-full-local-ca -file ca.crt -keystore cacerts -storepass changeit >/dev/null
chmod 644 ca.crt server.crt server.key cacerts
chmod 600 ca.key   # only certgen (root in the container) needs the CA key
echo "certgen: done"; ls -l
