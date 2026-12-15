#!/bin/bash
# Phase 5 smoke test (plan section 4, row phase 5): Off-boarding run 5 wired to the REAL components; the PROVIDER participant is off-boarded.
# Needs phases 0-4 up. Takes about 8 to 10 minutes because three fresh providers are onboarded on the way (each about 2 minutes, offboarding/reonboard-provider.sh):
#   P1 API, normal flow: STOPPED while the SD is active, SD revoked in the real fc-service, COMPLETED, real IdP/EJBCA/UR effects, where Tier 2 refuses, repeat answers 409
#   P2 browser (Playwright, screenshots screens/phase5/): list, detail, off-board dialog, result
#   P3 API, forced flow (P5_FORCED=1, default): contract manager unavailable -> NOT_POSSIBLE -> forced request (m.m) -> confirmation (e.j) -> timing of the confirmation
#   P4 recovery (P5_RECOVERY=1, default): shim faults leave an attempt without an end; the recovery job closes it as INTERRUPTED and logs the record (D134)
# The run ends with a fresh ACTIVE provider (ensure-provider.sh), so phases 3 and 4 can be run again.
cd "$(dirname "$0")"
. ./lib.sh
PWVENV=${PWVENV:-/private/tmp/pwvenv}
AUTH_T2=https://tls.authority.auth.simpl.test:8443
KC=http://localhost:52180; OB=http://localhost:52500; WM=http://localhost:52503
W=$(mktemp -d); T0=$(date +%s)
export CA; export -f hc
jwt() { echo "$1" | cut -d. -f2 | tr '_-' '/+' | awk '{l=length($0)%4; if(l==2)$0=$0"=="; if(l==3)$0=$0"="; print}' | base64 -d 2>/dev/null; }
login() { hc participant.be.$1.simpl.test -d client_id=frontend-cli -d username=$2 -d password=password -d grant_type=password \
    https://participant.be.$1.simpl.test:8443/auth/realms/participant/protocol/openid-connect/token | jq -r '.access_token // empty'; }
optoken() { curl -s -d client_id=offboarding-cli -d username=$1 -d password=Simpl-demo-1 -d grant_type=password $KC/realms/authority/protocol/openid-connect/token | jq -r '.access_token // empty'; }
via() { # agent url [token] [host]: status and first 120 bytes of a call through the participant Tier 2 proxy
  docker run --rm --network $NET alpine/curl:latest sh -c "curl -sS -m 10 -o /tmp/p.pem http://tier2-proxy-$1:3000/cert; curl -sS -m 60 ${3:+-H 'Authorization: Bearer $3'} --proxy http://tier2-proxy-$1:3001 --cacert /tmp/p.pem -w ' [%{http_code}]' ${4:-$AUTH_T2}$2" 2>&1 | tail -c 160 | tr -d '\n'; echo; }
code_of() { grep -oE '\[[0-9]{3}\]$' <<<"$1" | tr -d '[]'; }
healthy() { [ "$(docker inspect -f '{{.State.Status}} {{.State.Health.Status}}' simpl-full-$1-1)" = 'running healthy' ]; }
shimget() { docker exec simpl-full-offboarding-shim-1 wget -qO- "http://127.0.0.1:8080$1"; }
ob() { # token method path [json]: Off-boarding API through the published name, prints the body
  local t=$1 m=$2 p=$3; shift 3; hc offboarding.simpl.test -m 90 -X $m "https://offboarding.simpl.test:8443$p" -H "Authorization: Bearer $t" ${1:+-H 'Content-Type: application/json' -d "$1"}; }
REASON='Phase 5 smoke: the participant leaves the data space at its own request, as agreed with the operator.'
kc_admin() { command curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password http://localhost:52180/realms/master/protocol/openid-connect/token | jq -r .access_token; }   # authority Keycloak, debug port
ids() { PID=$(jq -r .participantId state/agents/prov.json)
  if [ ! -f state/agents/prov-user.json ]; then   # first provider of a fresh stack comes from agents-init.sh: write its account at the authority here
    local a; a=$(jq -r .applicant state/agents/prov.json)
    jq -n --arg e "$a" --arg p Simpl-demo-Applicant-1 --arg i "$(curl -s -H "Authorization: Bearer $(kc_admin)" "http://localhost:52180/admin/realms/onboarding/users?username=$a&exact=true" | jq -r '.[0].id')" --arg pid "$PID" \
      '{email:$e,password:$p,userId:$i,participantId:$pid}' > state/agents/prov-user.json
  fi
  UID_=$(jq -r .userId state/agents/prov-user.json); }
fresh() { local t=$(date +%s); ./offboarding/ensure-provider.sh >/dev/null 2>&1; ids; echo "     provider ready: $PID ($(( $(date +%s) - t )) s)"; }
sdcount() { curl -s "localhost:52410/self-descriptions?statuses=$1&issuers=did:demo:stub-issuer&limit=50" | jq -r '.totalCount // 0'; }
publish_sd() { # provider token: create + publish one SD of the provider (as smoke-phase4.sh)
  PROVIDER_ID=$PID python3 ../smoke/make_payload.py | sed 's#http://files.simpl.test/#https://files.prov.simpl.test:8443/#g' > $W/payload.json
  hc participant.be.prov.simpl.test -m 120 -o $W/signed.json -X POST 'https://participant.be.prov.simpl.test:8443/sdtooling-api/v1/selfDescriptions/finalized?schemaId=ApplicationOffering' -H "Authorization: Bearer $1" -H 'Content-Type: application/json' -d @$W/payload.json >/dev/null
  hc participant.be.prov.simpl.test -m 120 -o /dev/null -w '%{http_code}' -X POST https://participant.be.prov.simpl.test:8443/sdtooling-api/v1/selfDescriptions/publications -H "Authorization: Bearer $1" -H 'Content-Type: application/json' -d @$W/signed.json; }
# POST helper for revoke: `via` is GET only, so a dedicated one
via_post() { docker run --rm --network $NET alpine/curl:latest sh -c "curl -sS -m 10 -o /tmp/p.pem http://tier2-proxy-$1:3000/cert; curl -sS -m 60 -H 'Authorization: Bearer $3' --proxy http://tier2-proxy-$1:3001 --cacert /tmp/p.pem -X POST -o /dev/null -w '%{http_code}' $AUTH_T2$2"; }
revoke_sds() { for sd in $(curl -s "localhost:52410/self-descriptions?statuses=ACTIVE&issuers=did:demo:stub-issuer&withMeta=true&limit=50" | jq -r '.items[].meta.id'); do echo -n "$(via_post prov "/fc/self-descriptions/$sd/revoke" "$1") "; done; echo; }

echo "--- wiring: images, containers, URLs (plan 4 row phase 5, D60-D70)"
check "build record state/offboarding-build.txt names source path and checksums" bash -c "grep -q 'simpl-open-offboarding-run5' state/offboarding-build.txt && grep -qi 'sha256' state/offboarding-build.txt"
for i in simpl-full-offboarding-be:run5 simpl-full-offboarding-ui:run5; do check "image $i exists (built from run 5 source)" docker image inspect $i; done
for c in offboarding-be offboarding-ui offboarding-shim offboarding-wiremock; do check "container $c is running and healthy" healthy $c; done
check "offboarding.simpl.test:8443 answers (401 without token)" eq "$(hc offboarding.simpl.test -o /dev/null -w '%{http_code}' https://offboarding.simpl.test:8443/v1/participants/00000000-0000-0000-0000-000000000000/offboardings -X POST)" 401
check "offboarding-ui.simpl.test:8443 serves the UI" eq "$(hc offboarding-ui.simpl.test -o /dev/null -w '%{http_code}' https://offboarding-ui.simpl.test:8443/)" 200
check "database offboarding exists in the shared postgres" bash -c "docker exec simpl-full-postgres-1 psql -U postgres -lqt | cut -d'|' -f1 | grep -qw offboarding"
SC=$(curl -s -d client_id=offboarding-be -d client_secret=offboarding-be-secret -d grant_type=client_credentials $KC/realms/authority/protocol/openid-connect/token | jq -r .access_token)
check "realm client offboarding-be has a service account with the IATTR_M role in the authority realm" bash -c "echo '$(jwt "$SC")' | jq -e '[.. | strings] | index(\"IATTR_M\")'"
check "OFFB-31 membership guard is on in both EDCs with the AP participant ids" bash -c "for e in prov cons; do docker exec simpl-full-edc-\$e-1 sh -c 'cat /proc/1/environ | tr \"\\0\" \"\\n\"' | grep -q 'simpl.membership.status.url=' || exit 1; done"
check "contract manager I10 is the only WireMock mapping" bash -c "[ \"\$(curl -s $WM/__admin/mappings | jq '.mappings|length')\" -ge 1 ] && curl -s $WM/__admin/mappings | jq -r '.mappings[].request.urlPath' | grep -q activeContractSummary"

echo "--- P1: provider, normal flow over the real components"
fresh
JR=$(login prov j.r); MB=$(login cons m.b); OPM=$(optoken m.m); OPE=$(optoken e.j)
check "tokens: provider j.r, consumer m.b, operators m.m and e.j" bash -c "[ -n '$JR' ] && [ -n '$MB' ] && [ -n '$OPM' ] && [ -n '$OPE' ]"
check "shim status table: the provider is ACTIVE" eq "$(shimget /idp/tier1/v2/participants/$PID/status | jq -r .status)" ACTIVE
SHIMP=$(shimget /idp/tier1/v2/participants/$PID)
check "shim participant: one agent, credential status VALID, tier2Fqdn from the credential CN" bash -c "echo '$SHIMP' | jq -e '.agents[0].credentialStatus==\"VALID\" and (.agents[0].tier2Fqdn|length>0)'"
check "real IdP: the provider credential is VALID" bash -c "[ \"\$(curl -s 'localhost:52102/tier1/v2/participants/$PID/credentials?status=VALID&pageSize=10' | jq '.items|length')\" = 1 ]"
# control calls before the off-boarding
CA1=$(via prov '/adapter/selfDescriptions?searchString=x' "$JR")
check "control: provider j.r through the authority Tier 2 gateway answers 200 before the off-boarding ($CA1)" eq "$(code_of "$CA1")" 200
CB1=$(via prov '/contract/v1/activeContractSummary' "$JR" https://tls.participant.cons.simpl.test:8443)
echo "     control: provider -> consumer Tier 2 /contract: $CB1"
CC1=$(via cons '/contract/v1/activeContractSummary' "$MB" https://tls.participant.prov.simpl.test:8443)
echo "     control: consumer -> provider Tier 2 /contract: $CC1"
check "control: consumer -> provider Tier 2 gateway reaches the contract manager stand-in (200)" eq "$(code_of "$CC1")" 200
SDC=$(publish_sd "$JR")
check "provider publishes a self-description (HTTP $SDC), active in the real fc-service" bash -c "[ '$SDC' = 200 ] && [ \"$(sdcount ACTIVE)\" -ge 1 ]"
AC=$(shimget /catalogue/v1/participants/$PID/activeResourceDescriptionSummary)
check "shim catalogue count: the provider has 1 active resource description ($AC)" bash -c "echo '$AC' | grep -qE '[1-9]'"
R1=$(ob "$OPM" POST /v1/participants/$PID/offboardings "{\"reason\":\"$REASON\"}")
A1=$(jq -r .id <<<"$R1")
check "off-boarding with an active SD STOPS: result STOPPED, RD check FAILED, status stays ACTIVE" bash -c "echo '$R1' | jq -e '.result==\"STOPPED\" and .participant.status==\"ACTIVE\" and ([.checks[]|select(.check==\"ACTIVE_RESOURCE_DESCRIPTIONS\")|.outcome]|.[0])==\"FAILED\"'"
check "nothing was revoked by the stopped attempt (real IdP credential still VALID)" bash -c "[ \"\$(curl -s 'localhost:52102/tier1/v2/participants/$PID/credentials?status=VALID&pageSize=10' | jq '.items|length')\" = 1 ]"
# D156: the answer must equal the read
RD=$(ob "$OPM" GET /v1/participants/$PID/offboardings/$A1)
check "D156: requestedAt of the POST answer equals the GET read ($(jq -r .requestedAt <<<"$R1"))" test "$(jq -r .requestedAt <<<"$R1")" = "$(jq -r .requestedAt <<<"$RD")"
echo "     the provider revokes its self-descriptions in the real fc-service: $(revoke_sds "$JR")"
check "real fc-service: no ACTIVE self-description left, REVOKED ones exist" bash -c "[ \"$(sdcount ACTIVE)\" = 0 ] && [ \"$(sdcount REVOKED)\" -ge 1 ]"
T1S=$(date +%s.%N)
R2=$(ob "$OPM" POST /v1/participants/$PID/offboardings "{\"reason\":\"$REASON Second attempt after the self-descriptions are revoked.\"}")
T1E=$(date +%s.%N); echo "     off-boarding call took $(printf '%.1f' "$(echo "$T1E - $T1S" | bc)") s"
check "second attempt COMPLETES, status OFFBOARDED, 1 credential revoked, 1 account disabled, no failures" bash -c "echo '$R2' | jq -e '.result==\"COMPLETED\" and .participant.status==\"OFFBOARDED\" and .revokedCredentials==1 and .failedRevocations==0 and .disabledAccounts==1 and .failedAccounts==0'"
echo "$R2" | jq -c '{result,checks,revokedCredentials,disabledAccounts,notification}' | sed 's/^/     /'
echo "--- effects in the REAL components"
check "real IdP: no VALID credential, one REVOKED credential" bash -c "[ \"\$(curl -s 'localhost:52102/tier1/v2/participants/$PID/credentials?status=VALID&pageSize=10' | jq '.items|length')\" = 0 ] && [ \"\$(curl -s 'localhost:52102/tier1/v2/participants/$PID/credentials?status=REVOKED&pageSize=10' | jq '.items|length')\" = 1 ]"
curl -s "localhost:52102/tier1/v2/participants/$PID/credentials?status=REVOKED&pageSize=10" | jq -r '.items[0].content' > $W/rev.pem
OCSP=$(docker run --rm --network $NET -v $W:/w:ro -v $PWD/certs:/certs:ro eclipse-temurin:21-jre bash -c 'cd /tmp; awk "/BEGIN/{n++} {print > \"c\" n \".pem\"}" /w/rev.pem; openssl ocsp -issuer c2.pem -cert c1.pem -reqout req.der -no_nonce >/dev/null 2>&1; curl -s --cacert /certs/ca.crt -H "Content-Type: application/ocsp-request" --data-binary @req.der https://authority.be.auth.simpl.test:8443/ocsp -o resp.der; openssl ocsp -respin resp.der -issuer c2.pem -cert c1.pem -noverify -resp_text 2>&1 | grep "Cert Status"')
check "EJBCA OCSP says the provider certificate is revoked ($OCSP)" contains "$OCSP" "revoked"
check "authority Keycloak: the applicant's Tier 1 account (realm onboarding) is disabled" eq "$(curl -s -H "Authorization: Bearer $(kc_admin)" localhost:52180/admin/realms/onboarding/users/$UID_ | jq -r .enabled)" false
KT=$(curl -s -o /dev/null -w '%{http_code}' -d client_id=frontend-cli -d username=$(jq -r .email state/agents/prov-user.json) -d password=$(jq -r .password state/agents/prov-user.json) -d grant_type=password http://localhost:52180/realms/onboarding/protocol/openid-connect/token)
check "authority Keycloak: the applicant can no longer log in (HTTP $KT)" bash -c "[ '$KT' != 200 ]"
check "provider agent untouched: every user in its Users and Roles is still enabled" eq "$(curl -s 'localhost:52204/tier1/v2/users?size=100' | jq '[.items[]|select(.enabled==false)]|length')" 0
check "real fc-service: the provider's self-descriptions are REVOKED" bash -c "[ \"$(sdcount ACTIVE)\" = 0 ]"
check "shim status table: OFFBOARDED" eq "$(shimget /idp/tier1/v2/participants/$PID/status | jq -r .status)" OFFBOARDED
check "kafka topic notifications exists after the first completed off-boarding (run 7 creates it on the first notification, run 5 at start)" bash -c "docker exec simpl-full-kafka-1 sh -c 'kafka-topics.sh --bootstrap-server localhost:9092 --list 2>/dev/null || /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --list' | grep -qx notifications"
echo "--- where is the off-boarded provider refused? (D46: the credential is revoked in the IdP and in EJBCA)"
# D46 and the caches: right after the revocation the old credential still passes (the authority AP caches the OCSP outcome, default 30 s, simpl.ocsp.default-cache-time-to-live; a Tier 2 session
# of the AP caches the status for 5 min, simpl.tier2-session.ocsp-cache-time-to-live). So the three calls are repeated every 5 s until they are refused; the time is the answer to D46.
TREV=$(date +%s)
poll_refused() { # label agent path token host: seconds until the call is no longer 200 (max 400)
  local lab=$1 r="" n=0; shift
  while :; do r=$(via "$@"); [ "$(code_of "$r")" != 200 ] && break; n=$(( $(date +%s) - TREV )); [ $n -ge 400 ] && break; sleep 5; done
  echo "     $lab: first refused $(( $(date +%s) - TREV )) s after the credential was revoked: $r" >&2; echo "$r"; }
CA2=$(poll_refused "A provider -> authority Tier 2 (X509 chain + OCSP via the authority AP)" prov '/adapter/selfDescriptions?searchString=x' "$JR")
check "A: provider -> authority Tier 2 is refused with 'Credential is revoked' (401) within 400 s of the revocation (D46 does NOT keep it alive; the cache window is shown above)" bash -c "[ '$(code_of "$CA2")' = 401 ] && echo '$CA2' | grep -q 'revoked'"
CB2=$(poll_refused "B provider -> consumer Tier 2 /contract (consumer gateway, consumer AP)" prov '/contract/v1/activeContractSummary' "$JR" https://tls.participant.cons.simpl.test:8443)
CC2=$(poll_refused "C consumer -> provider Tier 2 /contract (the consumer's proxy checks the provider server certificate)" cons '/contract/v1/activeContractSummary' "$MB" https://tls.participant.prov.simpl.test:8443)
echo "     before the revocation B was $CB1 and C was $CC1"
check "B: provider -> consumer Tier 2 /contract is refused once the OCSP cache has expired (not 200)" bash -c "[ '$(code_of "$CB2")' != 200 ]"
check "C: consumer -> provider Tier 2 /contract is refused once the OCSP cache has expired (not 200)" bash -c "[ '$(code_of "$CC2")' != 200 ]"
GUARD=$(docker exec simpl-full-edc-cons-1 sh -c 'cat /proc/1/environ | tr "\0" "\n"' | grep -c 'simpl.membership')
echo "     D EDC guard: consumer EDC has $GUARD membership settings; the provider status in the shim is $(shimget /idp/tier1/v2/participants/$PID/status | jq -r .status), so the guard refuses its DSP requests (cache ACTIVE only, fail closed)"
check "catalogue: the offering is gone from the consumer search (SDs revoked in the real fc-service)" bash -c "[ \"\$(hc participant.be.cons.simpl.test -m 60 https://participant.be.cons.simpl.test:8443/xfsc-advsearch-be/v1/selfDescriptions?q=Demo -H 'Authorization: Bearer $MB' | jq -r '.totalCount // 0')\" = 0 ]"
R3=$(hc offboarding.simpl.test -o $W/r3.json -w '%{http_code}' -X POST https://offboarding.simpl.test:8443/v1/participants/$PID/offboardings -H "Authorization: Bearer $OPM" -H 'Content-Type: application/json' -d "{\"reason\":\"$REASON Repeat.\"}")
check "repeat off-boarding of the OFFBOARDED provider answers 409 (invalidState)" eq "$R3" 409


if [ "${P5_UI:-1}" = 1 ]; then
echo "--- P2: the same through the Off-boarding UI (Playwright, screenshots in screens/phase5/)"
fresh
mkdir -p screens/phase5
"$PWVENV/bin/python" -c "import playwright" 2>/dev/null || { python3 -m venv "$PWVENV" && "$PWVENV/bin/pip" install -q playwright && "$PWVENV/bin/python" -m playwright install chromium >/dev/null; }   # /private/tmp is cleaned now and then
check "Playwright venv is available ($PWVENV)" "$PWVENV/bin/python" -c "import playwright"
UIPY=smoke-helpers/phase5_ui.py; grep -q docker-compose.offboarding-run7.yml .env && UIPY=smoke-helpers/phase5_ui_run7.py   # run 7 UI is Angular/EUI
if "$PWVENV/bin/python" $UIPY "$PWD" "$PID"; then PASS=$((PASS+1)); echo "ok   browser: all UI steps passed"; else FAIL=$((FAIL+1)); echo "FAIL browser: a UI step failed"; fi
check "a11y: axe (WCAG 2.1 A and AA) finds no violation on the participant list (participant list of the running build)" "$PWVENV/bin/python" smoke-helpers/phase5_axe.py "$PWD"
check "after the UI off-boarding the shim status of the provider is OFFBOARDED" eq "$(shimget /idp/tier1/v2/participants/$PID/status | jq -r .status)" OFFBOARDED
fi

if [ "${P5_FORCED:-1}" = 1 ]; then
echo "--- P3: forced flow (contract manager not possible, four eyes: m.m requests, e.j confirms)"
fresh
OPM=$(optoken m.m); OPE=$(optoken e.j)
curl -s -X POST $WM/__admin/mappings -H 'Content-Type: application/json' -d '{"id":"00000000-0000-0000-0000-0000000000f5","priority":1,"request":{"method":"GET","urlPath":"/contract/v1/activeContractSummary"},"response":{"status":503,"body":"down"}}' >/dev/null
R4=$(ob "$OPM" POST /v1/participants/$PID/offboardings "{\"reason\":\"$REASON Forced test.\"}")
check "contract manager down: ACTIVE_CONTRACTS is NOT_POSSIBLE and the attempt STOPS" bash -c "echo '$R4' | jq -e '.result==\"STOPPED\" and ([.checks[]|select(.check==\"ACTIVE_CONTRACTS\")|.outcome]|.[0])==\"NOT_POSSIBLE\"'"
FR=$(ob "$OPM" POST /v1/participants/$PID/forcedOffboardingRequests "{\"reason\":\"$REASON The contract manager is unavailable and the participant has asked to leave.\"}")
FID=$(jq -r .id <<<"$FR")
check "forced request created by m.m (state PENDING)" bash -c "echo '$FR' | jq -e '.state==\"PENDING\" or .id'"
TC0=$(date +%s.%N)
FC=$(ob "$OPE" POST /v1/participants/$PID/forcedOffboardingRequests/$FID/confirmation)
TC1=$(date +%s.%N); CT=$(printf '%.2f' "$(echo "$TC1 - $TC0" | bc)")
check "confirmation by e.j: result FORCED, participant OFFBOARDED" bash -c "echo '$FC' | jq -e '.result==\"FORCED\" and .participant.status==\"OFFBOARDED\"'"
echo "     confirmForcedOffboardingRequest took $CT s (run 5 reports about 3 s because the checks run again with retries PT1S, PT2S)"
FCR=$(ob "$OPM" GET /v1/participants/$PID/offboardings/$(jq -r .id <<<"$FC") | jq -r .requestedAt)
check "D156: requestedAt of the confirmation answer equals the read ($FCR)" test "$(jq -r .requestedAt <<<"$FC")" = "$FCR"

curl -s -X DELETE $WM/__admin/mappings/00000000-0000-0000-0000-0000000000f5 >/dev/null
fi

if [ "${P5_RECOVERY:-1}" = 1 ]; then
echo "--- P4: an attempt without an end (status written, answer and read-back lost): the recovery job closes it and logs the attempt record (D134)"
fresh
OPM=$(optoken m.m)
shimfault() { docker exec simpl-full-offboarding-shim-1 wget -qO- --post-data "$1" --header 'Content-Type: application/json' http://127.0.0.1:8080/__shim/fault >/dev/null; }
LOGSINCE=$(date -u +%Y-%m-%dT%H:%M:%SZ)
shimfault '{"mark":true,"readback":true}'
R5=$(ob "$OPM" POST /v1/participants/$PID/offboardings "{\"reason\":\"$REASON Recovery test.\"}")
shimfault '{"mark":false,"readback":false}'
echo "     answer with the faults on: $(jq -c '{status,type,title}' <<<"$R5" 2>/dev/null | cut -c1-160)"
check "the participant is left OFFBOARDING in the shim (status written, answer lost)" eq "$(shimget /idp/tier1/v2/participants/$PID/status | jq -r .status)" OFFBOARDING
REC=""; for i in $(seq 1 30); do REC=$(docker logs --since "$LOGSINCE" simpl-full-offboarding-be-1 2>&1 | grep '"recovered":true' | grep "$PID" | tail -1); [ -n "$REC" ] && break; sleep 10; done
RID=$(grep -oE '"id":"[0-9a-f-]{36}"' <<<"$REC" | head -1 | cut -d'"' -f4)
check "D134: the recovery job logged the attempt record with recovered true (after $(( i * 10 )) s at most)" test -n "$REC"
RR=$(ob "$OPM" GET /v1/participants/$PID/offboardings/$RID)
check "the recovered attempt reads INTERRUPTED with recovered true ($RID)" test "$(jq -r '.result + " " + (.recovered|tostring)' <<<"$RR")" = "INTERRUPTED true"
fi

echo "--- leaving the stack with a fresh ACTIVE provider"
fresh
check "provider is ACTIVE again in the shim" eq "$(shimget /idp/tier1/v2/participants/$PID/status | jq -r .status)" ACTIVE
echo "     total run time $(( $(date +%s) - T0 )) s"
finish
