#!/bin/bash
# Dummy EJBCA client keystore and truststore for the Identity Provider (it wants both files at boot,
# application.yml spring.ssl.bundle.jks.ejbca). Created with keytool from the IdP image itself. Nothing talks to EJBCA.
set -e
cd "$(dirname "$0")"
IMG=${IDP_IMAGE:-code.europa.eu:4567/simpl/simpl-open/security/access-control-and-trust/identity-provider-federation/identity-provider/identity-provider-be:3.0.5}
[ -f keystore.p12 ] && [ -f truststore.jks ] && exit 0
rm -f keystore.p12 truststore.jks dummy.crt
docker run --rm --platform linux/amd64 --user "$(id -u):$(id -g)" -v "$PWD:/w" -w /w --entrypoint sh "$IMG" -c '
  keytool -genkeypair -alias superadmin -keyalg RSA -keysize 2048 -dname "CN=dummy-superadmin" -validity 3650 \
    -storetype PKCS12 -keystore keystore.p12 -storepass changeit -keypass changeit &&
  keytool -exportcert -alias superadmin -keystore keystore.p12 -storepass changeit -file dummy.crt &&
  keytool -importcert -noprompt -alias dummy -file dummy.crt -storetype JKS -keystore truststore.jks -storepass changeit &&
  rm dummy.crt' >/dev/null
ls -l keystore.p12 truststore.jks
