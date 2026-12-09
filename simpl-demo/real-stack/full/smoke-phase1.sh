#!/bin/bash
# Phase 1 smoke test (plan section 4, checks 1 to 7; check 8, the vault mode stretch, is not done). Prints ALL CHECKS PASSED.
# Host side calls use curl --resolve and --cacert (no sudo step needed). Debug ports on 127.0.0.1: AP 52105, IdP 52102.
cd "$(dirname "$0")"
. ./lib.sh
W=$(mktemp -d); trap 'rm -rf "$W"' EXIT
AP=http://localhost:52105; IDP=http://localhost:52102

# wait for the authority IAA to be up and initialised
for _ in $(seq 1 120); do
  [ "$(docker compose ps --format '{{.Health}}' 2>/dev/null | grep -c healthy)" -ge 14 ] && curl -fsS -m 5 $AP/tier1/v2/participant >/dev/null 2>&1 && break; sleep 5
done

# 1. EJBCA has the CAs
CAS=$(docker exec simpl-full-ejbca-1 /opt/keyfactor/bin/ejbca.sh ca listcas 2>&1 | grep 'CA Name')
check "1. ejbca.sh ca listcas shows SimplCA" contains "$CAS" 'CA Name: SimplCA'
check "1. ejbca.sh ca listcas shows OnBoardingCA" contains "$CAS" 'CA Name: OnBoardingCA'
check "1. the SuperAdmin keystore and truststore reached the shared volume (kubectl shim)" bash -c "[ -s state/ejbca-out/keystore.p12 ] && [ -s state/ejbca-out/truststore.jks ]"

# 2. Authentication Provider returns the authority participant and an active credential
P=$(curl -fsS $AP/tier1/v2/participant); PID=$(echo "$P" | jq -r .id)
check "2. AP /participant returns the authority participant (organization Authority)" eq "$(echo "$P" | jq -r .organization)" Authority
check "2. AP /participant has an id" nonempty "$PID"
curl -fsS -o "$W/cred.json" -w '%{http_code}' $AP/tier1/v2/credentials/active > "$W/code"
check "2. AP /credentials/active answers 200" eq "$(cat "$W/code")" 200
jq -r .content "$W/cred.json" > "$W/cred.pem"
check "2. the active credential is a certificate for tls.authority.auth.simpl.test" bash -c "openssl x509 -in $W/cred.pem -noout -subject | grep -q 'CN=tls.authority.auth.simpl.test'"

# 3. Identity Provider lists the authority participant with a VALID credential issued by OnBoardingCA
# the Identity Provider caps the page size at 10 and every smoke run adds participants, so read all pages (phase 2 fix; size=200 was silently cut to 10)
IP=$(for pg in $(seq 0 49); do curl -fsS "$IDP/tier1/v2/participants?size=10&page=$pg"; echo; done | jq -s '{items:[.[].items[]]}')
check "3. IdP lists the authority participant (isAuthority true)" eq "$(echo "$IP" | jq -r --arg p "$PID" '[.items[]|select(.id==$p)|.isAuthority][0]')" true
check "3. its credential status is VALID" eq "$(echo "$IP" | jq -r --arg p "$PID" '[.items[]|select(.id==$p)|.credential.status][0]')" VALID
check "3. the credential issuer is CN=OnBoardingCA" bash -c "openssl x509 -in $W/cred.pem -noout -issuer | grep -q 'CN=OnBoardingCA'"

# 4. OCSP through the Tier 1 gateway answers good. CA certificates come from the gateway route /ca/* (EJBCA certdist, PKCS7)
hc $T1H -fsS -o "$W/onb.p7" https://$T1/ca/OnBoardingCA; hc $T1H -fsS -o "$W/simpl.p7" https://$T1/ca/SimplCA
openssl pkcs7 -in "$W/onb.p7" -print_certs -out "$W/chain.pem" 2>/dev/null; openssl x509 -in "$W/chain.pem" -out "$W/onb.pem" 2>/dev/null
openssl pkcs7 -in "$W/simpl.p7" -print_certs -out "$W/simplca.pem" 2>/dev/null
check "4. /ca/OnBoardingCA through the gateway returns OnBoardingCA signed by SimplCA" bash -c "openssl verify -CAfile $W/simplca.pem $W/onb.pem | grep -q OK"
openssl ocsp -issuer "$W/onb.pem" -cert "$W/cred.pem" -reqout "$W/req.der" 2>/dev/null
hc $T1H -s -H 'Content-Type: application/ocsp-request' --data-binary @"$W/req.der" -o "$W/resp.der" https://$T1/ocsp
OCSP=$(openssl ocsp -respin "$W/resp.der" -issuer "$W/onb.pem" -cert "$W/cred.pem" -CAfile "$W/simplca.pem" -resp_text 2>&1)
check "4. OCSP request to https://$T1/ocsp: response status successful" contains "$OCSP" 'OCSP Response Status: successful'
check "4. OCSP answers good for the authority credential" contains "$OCSP" 'Cert Status: good'

# 5. password grant for m.t through the real plugin (realm authority, unpatched)
AT=$(curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password localhost:52180/realms/master/protocol/openid-connect/token | jq -r .access_token)
for u in m.t e.j; do
  id=$(curl -fsS -H "Authorization: Bearer $AT" "localhost:52180/admin/realms/authority/users?username=$u&exact=true" | jq -r '.[0].id')
  curl -fsS -o /dev/null -X PUT -H "Authorization: Bearer $AT" -H 'Content-Type: application/json' -d '{"type":"password","value":"Simpl-demo-1","temporary":false}' "localhost:52180/admin/realms/authority/users/$id/reset-password"
done
TOK=$(hc $T1H -fsS -d client_id=frontend-cli -d username=m.t -d password=Simpl-demo-1 -d grant_type=password "https://$T1/auth/realms/authority/protocol/openid-connect/token" | jq -r .access_token)
jwt() { echo "$1" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null; }
CL=$(jwt "$TOK")
check "5. token for m.t was issued (the plugin chain Keycloak, Users and Roles, AP works)" nonempty "$TOK"
check "5. token has client-roles with NOTARY" eq "$(echo "$CL" | jq -r '."client-roles"|index("NOTARY")!=null')" true
check "5. token has the identity_attributes claim" eq "$(echo "$CL" | jq -r 'has("identity_attributes")')" true
check "5. token participant_id equals the AP participant id" eq "$(echo "$CL" | jq -r .participant_id)" "$PID"
check "5. token issuer is https://$T1/auth/realms/authority" eq "$(echo "$CL" | jq -r .iss)" "https://$T1/auth/realms/authority"

# 6. Tier 2 gateway terminates TLS itself: chain to SimplCA, refuses a client without certificate
T2H=tls.authority.auth.simpl.test
cp "$W/simplca.pem" "$W/simplca-t2.pem"
T2=$(docker run --rm --network "$NET" -v "$W:/t:ro" eclipse-temurin:21-jre sh -c "echo | openssl s_client -connect $T2H:8443 -servername $T2H -CAfile /t/simplca-t2.pem -verify_return_error 2>&1")
check "6. Tier 2 gateway TLS verifies against SimplCA (Verify return code 0)" contains "$T2" 'Verify return code: 0 \(ok\)'
check "6. the Tier 2 server chain is credential, OnBoardingCA, SimplCA" bash -c 'grep -q "i:CN=OnBoardingCA" <<<"$1" && grep -q "i:CN=SimplCA" <<<"$1"' _ "$T2"
NOCERT=$(docker run --rm --network "$NET" -v "$W:/t:ro" eclipse-temurin:21-jre sh -c "curl -sS -m 10 --cacert /t/simplca-t2.pem -o /dev/null -w '%{http_code}' https://$T2H:8443/authApi/v1/info/version 2>&1")
check "6. a client without a certificate is refused (got HTTP $NOCERT or a TLS error)" contains "$NOCERT" '^(401|403)$|error|alert|SSL'
check "6. the Tier 2 gateway is not served by the proxy (alias resolves to its own container)" \
  bash -c "[ \"\$(docker run --rm --network $NET alpine/curl:latest getent hosts $T2H | awk '{print \$1}')\" = \"\$(docker inspect -f '{{(index .NetworkSettings.Networks \"$NET\").IPAddress}}' simpl-full-tier2-gateway-1)\" ]"

# 7. the 57 phase A and B checks on the new names
B=$(bash phase-b/smoke-b.sh 2>&1)
check "7. phase A and B smoke (57 checks) on the simpl.test names: ALL CHECKS PASSED" contains "$B" 'ALL CHECKS PASSED'
check "7. ... with 57 passed, 0 failed" contains "$B" 'passed 57, failed 0'
echo "$B" | grep -E '^FAIL' || true

# also: services stay up (T2 proxy has no health endpoint, so a process check)
check "tier2-proxy container is running" bash -c "[ \"\$(docker inspect -f '{{.State.Running}}' simpl-full-tier2-proxy-1)\" = true ]"
finish
