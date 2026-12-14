# Helpers of the phase A and B smoke test (copied from ../../iaa/lib.sh, URLs moved to the simpl.test names and the new debug ports).
# curl is wrapped so every call reaches the proxy on 127.0.0.1:8443 and trusts the local CA, with no sudo step needed.
PBDIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd); FULL=${FULL:-/Users/barrynauta/wt-offb/simpl-demo/real-stack/full}
CA=${CA:-$FULL/certs/ca.crt}
curl() { command curl --resolve authority.be.auth.simpl.test:8443:127.0.0.1 --cacert "$CA" "$@"; }
KC=${KC:-https://authority.be.auth.simpl.test:8443/auth}      # tokens come through the Tier 1 gateway, which publishes Keycloak under /auth
KCADM=${KCADM:-http://localhost:52180}                         # Keycloak admin API, debug port
GW=${GW:-https://authority.be.auth.simpl.test:8443}
ONB=${ONB:-http://localhost:52101}
IDP=${IDP:-http://localhost:52102}
SAP=${SAP:-http://localhost:52103}
UR=${UR:-http://localhost:52104}
NOTARY_USER=${NOTARY_USER:-m.t}          # role NOTARY in realm authority (authority.json)
MANAGER_USER=${MANAGER_USER:-e.j}        # role T2IAA_M, creates onboarding procedure templates
DEMO_PASSWORD=${DEMO_PASSWORD:-Simpl-demo-1}
APPLICANT_EMAIL=${APPLICANT_EMAIL:-aliza.clay@example.com}
APPLICANT_PASSWORD=${APPLICANT_PASSWORD:-Simpl-demo-Applicant-1}

token() {
  curl -fsS -d client_id=frontend-cli -d "username=$2" -d "password=$3" -d grant_type=password \
    "$KC/realms/$1/protocol/openid-connect/token" | jq -r .access_token
}
admin_token() {
  curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password \
    "$KCADM/realms/master/protocol/openid-connect/token" | jq -r .access_token
}
api() {
  local m=$1 u=$2 t=$3 b=${4:-}
  if [ -n "$b" ]; then
    curl -sS -X "$m" -H "Authorization: Bearer $t" -H 'Content-Type: application/json' -d "$b" -w '\n%{http_code}' "$u"
  else
    curl -sS -X "$m" -H "Authorization: Bearer $t" -w '\n%{http_code}' "$u"
  fi
}
