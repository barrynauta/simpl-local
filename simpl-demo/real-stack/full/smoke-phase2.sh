#!/bin/bash
# Phase 2 smoke test (plan section 4): CA constraint, all UIs behind the proxy, mail, and a full onboarding through the UIs with Playwright.
# Prints ALL CHECKS PASSED. Needs the stack running and the Playwright venv (PWVENV, default /private/tmp/pwvenv, with chromium installed).
# Nothing here needs Barry's /etc/hosts or keychain steps: curl uses --resolve and --cacert, Chromium uses a host resolver rule and trusts the
# proxy key by its hash (see smoke-helpers/phase2_ui.py).
cd "$(dirname "$0")"
. ./lib.sh
PWVENV=${PWVENV:-/private/tmp/pwvenv}
FEH=authority.fe.auth.simpl.test; FE=$FEH:8443
MPH=mailpit.simpl.test

# 0. Task 1: the local CA is name constrained
NC=$(openssl x509 -in certs/ca.crt -noout -ext nameConstraints 2>&1)
check "CA: nameConstraints is critical" bash -c "echo '$NC' | grep -q 'Name Constraints: critical'"
check "CA: permits DNS simpl.test and .simpl.test" bash -c "echo '$NC' | grep -q 'DNS:simpl.test' && echo '$NC' | grep -q 'DNS:.simpl.test'"
check "CA: excludes every IP address" bash -c "echo '$NC' | grep -q 'Excluded' && echo '$NC' | grep -q 'IP:0.0.0.0/0.0.0.0'"
check "CA: the server certificate chains to it" bash -c "openssl verify -CAfile certs/ca.crt certs/server.crt | grep -q OK"
T=$(mktemp -d); openssl req -newkey rsa:2048 -nodes -keyout $T/k -subj /CN=x -out $T/r 2>/dev/null
for san in DNS:example.com DNS:localhost IP:127.0.0.1 DNS:simpl.test.evil.com; do
  printf "subjectAltName=$san\nextendedKeyUsage=serverAuth\n" > $T/e; openssl x509 -req -in $T/r -CA certs/ca.crt -CAkey certs/ca.key -CAcreateserial -days 2 -extfile $T/e -out $T/c 2>/dev/null
  check "CA: a certificate for $san is NOT accepted" bash -c "! openssl verify -CAfile certs/ca.crt $T/c >/dev/null 2>&1"
done
printf "subjectAltName=DNS:anything.simpl.test\nextendedKeyUsage=serverAuth\n" > $T/e; openssl x509 -req -in $T/r -CA certs/ca.crt -CAkey certs/ca.key -CAcreateserial -days 2 -extfile $T/e -out $T/c 2>/dev/null
check "CA: a certificate for anything.simpl.test IS accepted" bash -c "openssl verify -CAfile certs/ca.crt $T/c | grep -q OK"
rm -rf $T
FP=$(openssl x509 -in certs/ca.crt -noout -fingerprint -sha256 | cut -d= -f2)
check "CA: JVM truststore (certs/cacerts) holds the new CA, same SHA-256 fingerprint" bash -c "docker run --rm -v $FULLDIR/certs:/c:ro eclipse-temurin:21-jre keytool -list -keystore /c/cacerts -storepass changeit -alias simpl-full-local-ca | grep -q '$FP'"
check "the CA key is not world readable" bash -c "[ \$(stat -f %Lp certs/ca.key) = 600 ]"

# 1. containers
for c in onboarding-fe identity-provider-fe users-roles-fe authentication-provider-fe sap-fe mailpit; do
  check "container $c is running and healthy" bash -c "[ \"\$(docker inspect -f '{{.State.Status}} {{if .State.Health}}{{.State.Health.Status}}{{end}}' simpl-full-$c-1)\" = 'running healthy' ]"
done
check "container landing is running" bash -c "[ \$(docker inspect -f '{{.State.Status}}' simpl-full-landing-1) = running ]"
check "container apprise is running, never restarted" bash -c "[ \"\$(docker inspect -f '{{.State.Status}} {{.RestartCount}}' simpl-full-apprise-1)\" = 'running 0' ]"

# 2. every front end answers behind the proxy, with the env.js of its realm
for pr in "/ Welcome" "/onboarding/ onboarding" "/identity-provider/ authority" "/users-roles/ authority" "/participant-utility/ authority" "/sap/ authority"; do
  set -- $pr
  check "https://$FE$1 answers 200" eq "$(hc $FEH -o /dev/null -w '%{http_code}' https://$FE$1)" 200
  [ "$1" != / ] && \
    check "env.js of $1 names realm $2 and https://authority.be.auth.simpl.test:8443/auth" bash -c "curl -sS --resolve $FEH:8443:127.0.0.1 --cacert $CA https://$FE${1}assets/env.js | grep -q 'keycloakConfig_realm\"\] = \"$2\"' && curl -sS --resolve $FEH:8443:127.0.0.1 --cacert $CA https://$FE${1}assets/env.js | grep -q 'authority.be.auth.simpl.test:8443/auth'"
done
check "https://$MPH:8443/ (mailpit UI) answers 200" eq "$(hc $MPH -o /dev/null -w '%{http_code}' https://$MPH:8443/)" 200
check "T1 gateway CORS allows the FE origin (preflight on the Keycloak realm URL)" bash -c "curl -sS --resolve $T1H:8443:127.0.0.1 --cacert $CA -D- -o /dev/null -X OPTIONS -H 'Origin: https://$FE' -H 'Access-Control-Request-Method: GET' https://$T1/tier1/v2/onboardingProcedureTemplates | grep -qi 'access-control-allow-origin: https://$FE'"
check "mail path: apprise answers /status on http://apprise:8000 inside the network" bash -c "docker run --rm --network $NET alpine/curl:latest -sS -m 10 http://apprise:8000/status | grep -q OK"

# 3. users and passwords the UI test needs (the realm file has only hashes), then the template
AT=$(curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password localhost:52180/realms/master/protocol/openid-connect/token | jq -r .access_token)
for u in m.t e.j m.m m.f; do
  id=$(curl -fsS -H "Authorization: Bearer $AT" "localhost:52180/admin/realms/authority/users?username=$u&exact=true" | jq -r '.[0].id')
  curl -fsS -o /dev/null -X PUT -H "Authorization: Bearer $AT" -H 'Content-Type: application/json' -d '{"type":"password","value":"Simpl-demo-1","temporary":false}' "localhost:52180/admin/realms/authority/users/$id/reset-password"
done
bash phase-b/seed.sh >/dev/null 2>&1
check "an onboarding template for CONSUMER exists (seeded by phase-b/seed.sh)" bash -c "[ \$(docker exec simpl-full-postgres-1 psql -U postgres -d auth_onboarding -At -c \"select count(*) from onboarding_procedure_template t join participant_type p on p.id=t.participant_type_id where p.value='CONSUMER'\") -ge 1 ]"

# 4. the onboarding through the UIs (Playwright, Chromium, screenshots in screens/phase2/)
mkdir -p screens/phase2
check "Playwright venv and chromium are available ($PWVENV)" test -x "$PWVENV/bin/python"
echo "--- browser steps"
if "$PWVENV/bin/python" smoke-helpers/phase2_ui.py "$FULLDIR"; then PASS=$((PASS+1)); echo "ok   browser: all UI steps passed"; else FAIL=$((FAIL+1)); echo "FAIL browser: a UI step failed"; fi
finish
