#!/usr/bin/env bash
# Smoke test of the running stack: the main flow as ga-admin, and the two access refusals.
set -euo pipefail
cd "$(dirname "$0")"
API=${API:-http://localhost:8296/v1}
TOKEN_URL=${TOKEN_URL:-http://localhost:8293/realms/simpl/protocol/openid-connect/token}
FILE=schema-manager-be/src/test/resources/schemas/data-offering.ttl
NAME="SmokeData$(date +%s)"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
fail() { echo "FAIL: $*" >&2; exit 1; }
token() {
  curl -sS -f -X POST "$TOKEN_URL" --data-urlencode grant_type=password --data-urlencode client_id=schema-tests \
    --data-urlencode "username=$1" --data-urlencode 'password=Password1!' \
    | python3 -I -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
}
expect() { # expect <wanted status> <actual status> <step>
  [ "$1" = "$2" ] || { echo "--- response body:"; cat "$TMP/body" 2>/dev/null; echo; fail "$3: wanted $1, got $2"; }
  echo "ok   $3 ($2)"
}

ADMIN=$(token ga-admin)
VIEWER=$(token ga-viewer)

# D7: only one RESOURCE schema per resource type is PUBLISHED. Replace the current one as D53 describes
# (revoke the old schema, then create the new one), so the new schema is PUBLISHED and can be revoked.
curl -sS -f -H "Authorization: Bearer $ADMIN" \
  "$API/schemas?schemaType=RESOURCE&resourceType=Data&status=PUBLISHED&pageSize=100" -o "$TMP/published"
for old in $(python3 -I -c 'import json,sys; [print(i["name"]) for i in json.load(open(sys.argv[1]))["metadata"]]' "$TMP/published"); do
  code=$(curl -sS -o "$TMP/body" -w '%{http_code}' -X PATCH -H "Authorization: Bearer $ADMIN" \
    -H 'Content-Type: application/json' -d '{"status":"REVOKED"}' "$API/schemas/$old")
  expect 200 "$code" "revoke the published Data schema $old first (D53)"
done

code=$(curl -sS -o "$TMP/body" -D "$TMP/headers" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" \
  -F "name=$NAME" -F "title=Smoke data schema" -F "description=Created by smoke.sh" -F "resourceType=Data" \
  -F "schemaFile=@$FILE;type=text/turtle" "$API/schemas")
expect 201 "$code" "create RESOURCE schema $NAME"
grep -qi "^location: .*/v1/schemas/$NAME/1" "$TMP/headers" || fail "Location header of the create"

code=$(curl -sS -o "$TMP/body" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" \
  -F "changelog=Second version by smoke.sh" -F "schemaFile=@$FILE;type=text/turtle" "$API/schemas/$NAME/versions")
expect 201 "$code" "create new version"
grep -q '"version":"2"' "$TMP/body" || fail "new version is not 2"

code=$(curl -sS -o "$TMP/body" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$API/schemas?pageSize=100")
expect 200 "$code" "list schemas"
grep -q "\"name\":\"$NAME\"" "$TMP/body" || fail "schema missing from the list"

code=$(curl -sS -o "$TMP/body" -D "$TMP/headers" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$API/schemas/$NAME")
expect 200 "$code" "get latest content"
grep -qi '^content-type: text/turtle' "$TMP/headers" || fail "latest content is not Turtle"
grep -q 'DataOfferingShape' "$TMP/body" || fail "latest content lacks the offering shape"

code=$(curl -sS -o "$TMP/body" -w '%{http_code}' -X PATCH -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"status":"REVOKED"}' "$API/schemas/$NAME")
expect 200 "$code" "revoke"
grep -q '"status":"REVOKED"' "$TMP/body" || fail "status after revoke"

code=$(curl -sS -o "$TMP/body" -w '%{http_code}' -H "Authorization: Bearer $VIEWER" \
  -F "name=${NAME}Viewer" -F "title=t" -F "description=d" -F "resourceType=Data" \
  -F "schemaFile=@$FILE;type=text/turtle" "$API/schemas")
expect 403 "$code" "ga-viewer cannot create"

code=$(curl -sS -o "$TMP/body" -w '%{http_code}' "$API/schemas")
expect 401 "$code" "no token is refused"

echo "SMOKE PASSED"
