#!/usr/bin/env bash
# Set the test user passwords through the Keycloak admin REST API (E101, E111, E114).
# Passwords are not embedded in the realm JSON; this runs once Keycloak is healthy.
set -euo pipefail

BASE="${KEYCLOAK_URL:-http://localhost:8483}"

admin_token() {
  curl -fsS -X POST "$BASE/realms/master/protocol/openid-connect/token" \
    -d "client_id=admin-cli" -d "username=admin" -d "password=admin" -d "grant_type=password" \
    | python3 -c 'import sys,json; print(json.load(sys.stdin)["access_token"])'
}

TOKEN=$(admin_token)

# The offboarding-be service account mints a client-credentials token with a narrow scope
# (E101). Keycloak only issues a scope in a token if the scope is a defined realm client
# scope and is assigned to the requesting client. Create the scopes and assign them to
# offboarding-be here, after the realm import, instead of in the realm JSON: a clientScopes
# entry in the realm import would replace Keycloak's built-in scopes (roles, profile, ...)
# and drop realm roles from every token.
ensure_service_scopes() {
  local scope
  local realm="$1"
  local client_id="$2"
  local token="$3"
  for scope in participant:read participant:offboard resourceDescription:read user:disable tier1Users:read; do
    local scope_id
    scope_id=$(curl -fsS -H "Authorization: Bearer $token" \
      "$BASE/admin/realms/$realm/client-scopes" \
      | python3 -c 'import sys,json; d=json.load(sys.stdin); print(next((s["id"] for s in d if s["name"]=="'"$scope"'"), ""))')
    if [ -z "$scope_id" ]; then
      scope_id=$(curl -fsS -X POST -H "Authorization: Bearer $token" -H "Content-Type: application/json" \
        "$BASE/admin/realms/$realm/client-scopes" \
        -d "{\"name\": \"$scope\", \"protocol\": \"openid-connect\", \"attributes\": {\"include.in.token.scope\": \"true\"}}" \
        | python3 -c 'import sys,json; print(json.load(sys.stdin)["id"])')
    fi
    local cid
    cid=$(curl -fsS -H "Authorization: Bearer $token" \
      "$BASE/admin/realms/$realm/clients?clientId=$client_id" \
      | python3 -c 'import sys,json; d=json.load(sys.stdin); print(d[0]["id"] if d else "")')
    [ -n "$cid" ] || { echo "client $client_id not found in $realm" >&2; return 1; }
    curl -fsS -X PUT -H "Authorization: Bearer $token" \
      "$BASE/admin/realms/$realm/clients/$cid/optional-client-scopes/$scope_id" >/dev/null
  done
  echo "service scopes ready in $realm"
}

ensure_service_scopes simpl offboarding-be "$TOKEN"

users=(
  "operator1 operator1-pw IATTR_M"
  "operator2 operator2-pw IATTR_M"
  "operator3 operator3-pw IATTR_M"
  "notary1 notary1-pw NOTARY"
  "usermgr1 usermgr1-pw T1UAR_M"
  "other1 other1-pw SD_PUBLISHER"
  "noroles1 noroles1-pw"
  "operator-clientrole operator-clientrole-pw"
)

for entry in "${users[@]}"; do
  read -r username password _ <<<"$entry"
  # Find the user id (the realm import created the users without credentials).
  uid=$(curl -fsS -H "Authorization: Bearer $TOKEN" \
    "$BASE/admin/realms/simpl/users?username=$username&exact=true" \
    | python3 -c 'import sys,json; d=json.load(sys.stdin); print(d[0]["id"] if d else "")')
  if [ -z "$uid" ]; then
    echo "user $username not found; creating" >&2
    uid=$(curl -fsS -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
      "$BASE/admin/realms/simpl/users" \
      -d "{\"username\": \"$username\", \"enabled\": true}" \
      | python3 -c 'import sys,json; print(json.load(sys.stdin)["id"] if "id" in json.load(sys.stdin) else "")' 2>/dev/null || true)
  fi
  [ -n "$uid" ] || { echo "cannot create $username" >&2; continue; }
  curl -fsS -X PUT -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
    "$BASE/admin/realms/simpl/users/$uid" \
    -d "{\"email\": \"$username@example.test\", \"emailVerified\": true, \"firstName\": \"$username\", \"lastName\": \"Test\"}" >/dev/null
  curl -fsS -X PUT -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
    "$BASE/admin/realms/simpl/users/$uid/reset-password" \
    -d "{\"type\": \"password\", \"value\": \"$password\", \"temporary\": false}" >/dev/null
  echo "set password for $username"
done

# The 'other' realm users (E111, another issuer): operator1 is enough for the suite.
TOKEN=$(admin_token)
for entry in "operator1 operator1-pw IATTR_M" "operator2 operator2-pw IATTR_M" "operator3 operator3-pw IATTR_M" \
            "notary1 notary1-pw NOTARY" "usermgr1 usermgr1-pw T1UAR_M" "other1 other1-pw SD_PUBLISHER" "noroles1 noroles1-pw"; do
  read -r username password _ <<<"$entry"
  uid=$(curl -fsS -H "Authorization: Bearer $TOKEN" \
    "$BASE/admin/realms/other/users?username=$username&exact=true" \
    | python3 -c 'import sys,json; d=json.load(sys.stdin); print(d[0]["id"] if d else "")')
  if [ -z "$uid" ]; then
    uid=$(curl -fsS -X POST -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
      "$BASE/admin/realms/other/users" \
      -d "{\"username\": \"$username\", \"enabled\": true}" \
      | python3 -c 'import sys,json; print(json.load(sys.stdin).get("id",""))' 2>/dev/null || true)
  fi
  [ -n "$uid" ] || continue
  curl -fsS -X PUT -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
    "$BASE/admin/realms/other/users/$uid" \
    -d "{\"email\": \"$username@example.test\", \"emailVerified\": true, \"firstName\": \"$username\", \"lastName\": \"Test\"}" >/dev/null
  curl -fsS -X PUT -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
    "$BASE/admin/realms/other/users/$uid/reset-password" \
    -d "{\"type\": \"password\", \"value\": \"$password\", \"temporary\": false}" >/dev/null
  echo "set password for other/$username"
done
