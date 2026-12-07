# Shared helpers for seed.sh and smoke.sh. Source it, do not run it.
KC=${KC:-http://localhost:51100/auth}             # tokens come through the Tier 1 gateway, which publishes Keycloak under /auth
KCADM=${KCADM:-http://localhost:51180}             # Keycloak admin API, direct (the gateway does not route /admin)
GW=${GW:-http://localhost:51100}
ONB=${ONB:-http://localhost:51101}
IDP=${IDP:-http://localhost:51102}
SAP=${SAP:-http://localhost:51103}
UR=${UR:-http://localhost:51104}
NOTARY_USER=${NOTARY_USER:-m.t}          # role NOTARY in realm authority (authority.json)
MANAGER_USER=${MANAGER_USER:-e.j}        # role T2IAA_M, creates onboarding procedure templates
DEMO_PASSWORD=${DEMO_PASSWORD:-Simpl-demo-1}
APPLICANT_EMAIL=${APPLICANT_EMAIL:-aliza.clay@example.com}   # realm onboarding has registrationEmailAsUsername true, so the username is the e-mail
APPLICANT_PASSWORD=${APPLICANT_PASSWORD:-Simpl-demo-Applicant-1}   # realm onboarding password policy: length 10, upper, lower, special

# token <realm> <user> <password>  -> access token of the public client frontend-cli (password grant)
token() {
  curl -fsS -d client_id=frontend-cli -d "username=$2" -d "password=$3" -d grant_type=password \
    "$KC/realms/$1/protocol/openid-connect/token" | jq -r .access_token
}
# admin_token -> Keycloak master admin token
admin_token() {
  curl -fsS -d client_id=admin-cli -d username=admin -d password=admin -d grant_type=password \
    "$KCADM/realms/master/protocol/openid-connect/token" | jq -r .access_token
}
# api <method> <url> <token> [json body]  -> body on stdout, HTTP code on fd 3 (or ignored)
api() {
  local m=$1 u=$2 t=$3 b=${4:-}
  if [ -n "$b" ]; then
    curl -sS -X "$m" -H "Authorization: Bearer $t" -H 'Content-Type: application/json' -d "$b" -w '\n%{http_code}' "$u"
  else
    curl -sS -X "$m" -H "Authorization: Bearer $t" -w '\n%{http_code}' "$u"
  fi
}
