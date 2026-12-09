#!/bin/sh
# Seeds the OpenBao KV v2 engine "secret" with the paths the real charts read (plan 2.3).
# Path layout: authority-iaa-chart v1.9.25 charts/templates/application.yaml "vault:<engine>/data/<ns>-<name>#<key>":
#   <ns>-keycloak#admin (:99,:128), <ns>-postgres-passwords#<ns>-<service> (:120,:133 and one per database),
#   <ns>-ejbca#keystorepass (:227), <common>-kafka-credentials#<ns>_<user> (:886 tier2gw, :951 usersroles, :1085 authprovider).
# Compose has no bank-vaults webhook, so no Simpl image reads this at runtime (deviation D6). The compose files carry the path
# as a comment next to every value taken from here. smoke-phase0.sh reads them back.
# Namespace tags used here: auth (authority), prov (data provider), cons (consumer), common (shared).
set -eu
export BAO_ADDR=${BAO_ADDR:-http://openbao:8200}
export BAO_TOKEN=${BAO_TOKEN:-root}
until bao status >/dev/null 2>&1; do sleep 1; done
bao secrets list | grep -q '^secret/' || bao secrets enable -path=secret -version=2 kv >/dev/null

for ns in auth prov cons; do
  bao kv put -mount=secret "$ns-keycloak" admin=admin onboarding_sa=etpHbOnfoRQIXzzBUoa9gEPp2ophrqCS >/dev/null   # onboarding_sa = secret of client onboarding-sa in onboarding.json
done
bao kv put -mount=secret auth-ejbca keystorepass=changeit >/dev/null

# one postgres password per database, name = user = password (init/01-databases.sh)
for ns in auth prov cons; do
  case $ns in
    auth) svcs="keycloak ejbca onboarding identityprovider securityattributesprovider usersroles authenticationprovider";;
    *)    svcs="keycloak usersroles authenticationprovider consentmanagement";;
  esac
  args=""
  for s in $svcs; do args="$args $ns-$s=${ns}_$s"; done
  # shellcheck disable=SC2086
  bao kv put -mount=secret "$ns-postgres-passwords" $args >/dev/null
done

# kafka users as in the charts; our Redpanda is PLAINTEXT (deviation D4), the values are kept for the layout only
for ns in auth prov cons; do
  bao kv put -mount=secret "common-kafka-credentials-$ns" "${ns}_usersroles=usersroles-secret" "${ns}_authprovider=authprovider-secret" "${ns}_tier2gw=tier2gw-secret" >/dev/null
done
bao kv put -mount=secret common-redis redis=redis >/dev/null
echo "openbao seeded"
