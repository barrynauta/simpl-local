#!/usr/bin/env bash
# Error-path checks of the UI stack: nginx serves the app and proxies /v1 to the backend with the decided answers.
# Needs the stack running (bash stack.sh up). Usage: bash frontend/e2e/check.sh
set -uo pipefail
UI=${UI_URL:-http://localhost:4533}
TOKEN_URL=${TOKEN_URL:-http://localhost:8293/realms/simpl/protocol/openid-connect/token}
HERE=$(cd "$(dirname "$0")" && pwd)
TEMPLATE="$HERE/../../fixtures/resource-schema.ttl.template"
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
PASS=0
FAIL=0

check() { # name expected actual
  if [ "$2" = "$3" ]; then PASS=$((PASS + 1)); echo "PASS $1"; else FAIL=$((FAIL + 1)); echo "FAIL $1: expected $2, got $3"; fi
}
token() {
  curl -s -d grant_type=password -d client_id=schema-tests -d "username=$1" --data-urlencode 'password=Password1!' "$TOKEN_URL" |
    python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
}
field() { python3 -c "import json,sys; print(json.load(open(sys.argv[1])).get(sys.argv[2], ''))" "$1" "$2"; }

ADMIN=$(token ga-admin)
VIEWER=$(token ga-viewer)
RUN=$(date +%s)$RANDOM
NAME="UiCheck${RUN}"
sed "s/@TYPE@/Data/; s/@NOTE@/ui check/" "$TEMPLATE" > "$TMP/ok.ttl"
printf 'not turtle' > "$TMP/bad.txt"
printf '@prefix ex: <http://example.org/> .\nex:a ex:b' > "$TMP/broken.ttl"

check "index served" 200 "$(curl -s -o "$TMP/index.html" -w '%{http_code}' "$UI/")"
check "index is the app" 1 "$(grep -c 'id="app"' "$TMP/index.html")"
check "SPA fallback on a deep link" 200 "$(curl -s -o /dev/null -w '%{http_code}' "$UI/schemas/$NAME?schemaType=RESOURCE")"
check "healthz" 200 "$(curl -s -o /dev/null -w '%{http_code}' "$UI/healthz")"
check "CSP header" 1 "$(curl -s -I "$UI/" | grep -ci '^content-security-policy:.*connect-src')"

code=$(curl -s -o "$TMP/r" -w '%{http_code}' "$UI/v1/schemas")
check "401 without token through the proxy" 401 "$code"
check "401 problem type" "urn:problem-type:simpl:unauthorized" "$(field "$TMP/r" type)"

check "200 list with ga-admin through the proxy" 200 \
  "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$UI/v1/schemas?schemaType=RESOURCE")"

code=$(curl -s -o "$TMP/r" -w '%{http_code}' -H "Authorization: Bearer $VIEWER" -F "schemaFile=@$TMP/ok.ttl" \
  -F "name=$NAME" -F title=T -F description=D -F resourceType=Data "$UI/v1/schemas")
check "403 for ga-viewer on create" 403 "$code"
check "403 problem type" "urn:problem-type:simpl:forbidden" "$(field "$TMP/r" type)"

code=$(curl -s -o "$TMP/r" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" -F "schemaFile=@$TMP/bad.txt" \
  -F "name=$NAME" -F title=T -F description=D -F resourceType=Data "$UI/v1/schemas")
check "400 for a file that is not .ttl" 400 "$code"
check "400 detail" "Invalid file extension." "$(field "$TMP/r" detail)"

code=$(curl -s -o "$TMP/r" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" -F "schemaFile=@$TMP/broken.ttl" \
  -F "name=$NAME" -F title=T -F description=D -F resourceType=Data "$UI/v1/schemas")
check "400 for invalid Turtle" 400 "$code"
check "400 syntax prefix" "Syntax Error: " "$(field "$TMP/r" detail | cut -c1-14)"

check "201 create through the proxy" 201 "$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $ADMIN" \
  -F "schemaFile=@$TMP/ok.ttl" -F "name=$NAME" -F title=T -F description=D -F resourceType=Data "$UI/v1/schemas")"
code=$(curl -s -o "$TMP/r" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" -F "schemaFile=@$TMP/ok.ttl" \
  -F "name=$NAME" -F title=T -F description=D -F resourceType=Data "$UI/v1/schemas")
check "409 duplicate name" 409 "$code"
check "409 problem type" "urn:problem-type:simpl:conflict" "$(field "$TMP/r" type)"

code=$(curl -s -o "$TMP/r" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$UI/v1/schemas/Missing${RUN}?schemaType=RESOURCE")
check "404 latest content of an unknown schema" 404 "$code"
check "404 iana problem type" "urn:problem-type:iana:notFound" "$(field "$TMP/r" type)"

code=$(curl -s -o /dev/null -D "$TMP/h" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$UI/v1/schemas/$NAME?schemaType=RESOURCE")
check "200 latest content through the proxy" 200 "$code"
check "Location uses the UI host" 1 "$(grep -ci "^location: http://localhost:4533/v1/schemas/$NAME/1" "$TMP/h")"

echo "e2e error paths: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
