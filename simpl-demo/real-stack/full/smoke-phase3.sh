#!/bin/bash
# Phase 3 smoke test (plan section 4): provider and consumer agents (IAA part). Prints ALL CHECKS PASSED.
# Needs the stack up, agents-init.sh prov and cons done, and the Playwright venv (PWVENV, default /private/tmp/pwvenv).
cd "$(dirname "$0")"
. ./lib.sh
./offboarding/ensure-provider.sh   # phase 5: an off-boarded provider is replaced by a fresh one first (D66)
PWVENV=${PWVENV:-/private/tmp/pwvenv}
AUTH_T2=https://tls.authority.auth.simpl.test:8443
jwt() { echo "$1" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null; }
login() { # agent user -> access token from the participant realm through the T1 gateway
  hc participant.be.$1.simpl.test -d client_id=frontend-cli -d username=$2 -d password=password -d grant_type=password \
    https://participant.be.$1.simpl.test:8443/auth/realms/participant/protocol/openid-connect/token | jq -r '.access_token // empty'
}
# macOS bash is 3.2: no associative arrays
apport() { [ "$1" = prov ] && echo 52205 || echo 52305; }
urport() { [ "$1" = prov ] && echo 52204 || echo 52304; }
luser() { [ "$1" = prov ] && echo d.c || echo m.b; }   # the consumer realm has no d.c
for x in prov cons; do
  echo "--- agent $x"
  for c in keycloak-$x authentication-provider-be-$x users-roles-be-$x tier1-gateway-$x tier2-gateway-$x users-roles-fe-$x authentication-provider-fe-$x; do
    check "container $c is running and healthy" bash -c "[ \"\$(docker inspect -f '{{.State.Status}} {{.State.Health.Status}}' simpl-full-$c-1)\" = 'running healthy' ]"
  done
  check "container tier2-proxy-$x is running" bash -c "[ \"\$(docker inspect -f '{{.State.Status}}' simpl-full-tier2-proxy-$x-1)\" = running ]"
  P=$(curl -fsS localhost:$(apport $x)/tier1/v2/participant)
  check "$x AP /participant returns the organisation" nonempty "$(echo "$P" | jq -r .organization)"
  check "$x AP /participant has an id" nonempty "$(echo "$P" | jq -r .id)"
  CC=$(curl -fsS localhost:$(apport $x)/tier1/v2/credentials/active | jq -r .content)
  check "$x AP /credentials/active is a certificate issued by the authority CA (OnBoardingCA)" bash -c "echo '$CC' | openssl x509 -noout -issuer | grep -q OnBoardingCA"
  check "$x credential is valid now and carries CN tls.participant.$x.simpl.test" bash -c "echo '$CC' | openssl x509 -noout -checkend 3600 -subject | grep -q 'CN *= *tls.participant.$x.simpl.test'"
  T=$(login $x $(luser $x))
  C=$(jwt "$T")
  check "$x plugin login of $(luser $x) gives a token" nonempty "$T"
  check "$x token claim participant_id equals the AP participant id" eq "$(echo "$C" | jq -r .participant_id)" "$(echo "$P" | jq -r .id)"
  check "$x token has client-roles and a credential_id" bash -c "echo '$C' | jq -e '.\"client-roles\"|length>0' && echo '$C' | jq -e '.credential_id|length>10'"
  check "$x token has an identity_attributes claim" bash -c "echo '$C' | jq -e 'has(\"identity_attributes\")'"
  TJ=$(login $x j.r)
  check "$x j.r token carries identity attributes of the role (role attribute within the participant attributes)" bash -c "echo '$(jwt "$TJ")' | jq -e '.identity_attributes|length>0'"
  check "$x tier2-proxy GET /cert answers 200 with a certificate" bash -c "docker run --rm --network $NET alpine/curl:latest -sS -m 10 http://tier2-proxy-$x:3000/cert | grep -q 'BEGIN CERTIFICATE'"
done

echo "--- mTLS towards the authority Tier 2 gateway (via each participant's tier2-proxy, which presents the agent credential)"
via() { # agent url [token]: HTTP status of a call through the participant proxy
  docker run --rm --network $NET alpine/curl:latest sh -c "curl -sS -m 10 -o /tmp/p.pem http://tier2-proxy-$1:3000/cert; curl -sS -m 40 ${3:+-H 'Authorization: Bearer $3'} --proxy http://tier2-proxy-$1:3001 --cacert /tmp/p.pem -o /dev/null -w '%{http_code}' $AUTH_T2$2"
}
check "consumer (attribute CONSUMER): /authApi/v1/info/version through the proxy answers 200" eq "$(via cons /authApi/v1/info/version)" 200
check "provider (no CONSUMER): same call is refused, 403" eq "$(via prov /authApi/v1/info/version)" 403
echo "     (provider status: $(via prov /authApi/v1/info/version), consumer status: $(via cons /authApi/v1/info/version))"
NOCERT=$(in_net -v $CA:/ca.crt:ro alpine/curl:latest -sS -m 20 -k -o /dev/null -w '%{http_code}' $AUTH_T2/authApi/v1/info/version 2>&1)
check "without a client certificate the same call is refused (got HTTP $NOCERT)" bash -c "[ '$NOCERT' = 403 ] || [ '$NOCERT' = 401 ] || [ '$NOCERT' = 000 ]"
JR=$(login prov j.r)
PROVJR=$(via prov /adapter/participants/resourceDescriptions "$JR")
check "provider j.r (attribute DATA_PROVIDER_PUBLISHER) passes the ABAC of /adapter/participants/resourceDescriptions (got $PROVJR, not 403; the adapter service is not part of phase 3)" bash -c "[ '$PROVJR' != 403 ] && [ '$PROVJR' != 000 ]"
JRC=$(login cons j.r)
check "consumer j.r without publisher attribute is refused on /adapter/participants/resourceDescriptions (403)" eq "$(via cons /adapter/participants/resourceDescriptions "$JRC")" 403

echo "--- credential flow through the UIs (Playwright, screenshots in screens/phase3/), consumer agent, fresh participant"
mkdir -p screens/phase3
check "Playwright venv is available ($PWVENV)" test -x "$PWVENV/bin/python"
check "UI mode of agents-init.sh onboards a new consumer participant (no credential yet)" bash -c "UI_CREDENTIAL=1 ./agents-init.sh cons >/dev/null"
if "$PWVENV/bin/python" smoke-helpers/phase3_ui.py "$FULLDIR"; then PASS=$((PASS+1)); echo "ok   browser: all UI steps passed"; else FAIL=$((FAIL+1)); echo "FAIL browser: a UI step failed"; fi
UIORG=$(jq -r .organization state/agents/cons-ui.json)
curl -fsS -o /dev/null -X POST localhost:52305/tier1/v2/identityAttributes/synchronize
check "after the UI flow the consumer AP is the new participant ($UIORG)" eq "$(curl -fsS localhost:52305/tier1/v2/participant | jq -r .organization)" "$UIORG"
for _ in $(seq 1 12); do [ "$(via cons /authApi/v1/info/version)" = 200 ] && break; sleep 5; done
check "consumer with the credential installed through the UI: mTLS call to the authority Tier 2 answers 200 (T2 gateway and proxy picked it up)" eq "$(via cons /authApi/v1/info/version)" 200
check "consumer plugin login still works after the UI credential (credential_id claim)" bash -c "echo '$(jwt "$(login cons m.b)")' | jq -e '.credential_id|length>10'"
finish
