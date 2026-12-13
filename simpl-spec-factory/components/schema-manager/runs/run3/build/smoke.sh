#!/usr/bin/env bash
# Smoke test of the running stack (finish line of the build profile):
# token for ga-admin, create a RESOURCE schema, new version, list, latest content, revoke;
# ga-viewer gets 403 on create; no token gets 401.
set -euo pipefail
cd "$(dirname "$0")"
API_URL="${API_URL:-http://localhost:8296/v1}"
TOKEN_URL="${TOKEN_URL:-http://localhost:8293/realms/simpl/protocol/openid-connect/token}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
FAILED=0

token() {
  curl -fsS -d grant_type=password -d client_id=schema-tests -d "username=$1" --data-urlencode 'password=Password1!' "$TOKEN_URL" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])'
}

check() { # name expected actual
  if [ "$2" = "$3" ]; then echo "PASS $1 ($3)"; else echo "FAIL $1: expected $2, got $3"; FAILED=1; fi
}

ADMIN="$(token ga-admin)"
VIEWER="$(token ga-viewer)"
RUN="$(date +%s)$RANDOM"
NAME="Smoke${RUN}"
# Its own resource type is not possible (D6 knows three); the schema may be stored as REVOKED when another
# Application schema is already PUBLISHED (D7). The smoke test accepts both.
sed 's/@TYPE@/Application/; s/@NOTE@/first/' fixtures/resource-schema.ttl.template > "$TMP/v1.ttl"
sed 's/@TYPE@/Application/; s/@NOTE@/second/' fixtures/resource-schema.ttl.template > "$TMP/v2.ttl"

code=$(curl -s -o "$TMP/create.json" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" \
  -F "schemaFile=@$TMP/v1.ttl;type=text/turtle" -F "name=$NAME" -F "title=Smoke $RUN" -F "description=Smoke test" \
  -F resourceType=Application -F schemaType=RESOURCE "$API_URL/schemas")
check "create RESOURCE schema" 201 "$code"

code=$(curl -s -o "$TMP/version.json" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" \
  -F "schemaFile=@$TMP/v2.ttl;type=text/turtle" -F "changelog=Second version" "$API_URL/schemas/$NAME/versions")
check "create new version" 201 "$code"
check "new version is 2" 2 "$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["version"])' "$TMP/version.json")"

code=$(curl -s -o "$TMP/list.json" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$API_URL/schemas?resourceType=Application&pageSize=1000")
check "list schemas" 200 "$code"
check "schema in list" yes "$(python3 -c 'import json,sys; print("yes" if any(m["name"]==sys.argv[2] for m in json.load(open(sys.argv[1]))["metadata"]) else "no")' "$TMP/list.json" "$NAME")"

code=$(curl -s -D "$TMP/latest.h" -o "$TMP/latest.ttl" -w '%{http_code}' -H "Authorization: Bearer $ADMIN" "$API_URL/schemas/$NAME")
check "get latest content" 200 "$code"
check "latest is version 2" yes "$(grep -qi "^location: .*/schemas/$NAME/2" "$TMP/latest.h" && grep -q second "$TMP/latest.ttl" && echo yes || echo no)"

status_before=$(python3 -c 'import json,sys; print([m["status"] for m in json.load(open(sys.argv[1]))["metadata"] if m["name"]==sys.argv[2]][0])' "$TMP/list.json" "$NAME")
code=$(curl -s -o "$TMP/revoke.json" -w '%{http_code}' -X PATCH -H "Authorization: Bearer $ADMIN" \
  -H 'Content-Type: application/json' -d '{"status":"REVOKED"}' "$API_URL/schemas/$NAME")
if [ "$status_before" = "PUBLISHED" ]; then check "revoke" 200 "$code"; else check "revoke (already REVOKED, D10)" 409 "$code"; fi

code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $VIEWER" \
  -F "schemaFile=@$TMP/v1.ttl;type=text/turtle" -F "name=Viewer$RUN" -F "title=t" -F "description=d" \
  -F resourceType=Application "$API_URL/schemas")
check "ga-viewer create is forbidden" 403 "$code"

code=$(curl -s -o /dev/null -w '%{http_code}' "$API_URL/schemas")
check "no token is unauthorized" 401 "$code"

if [ "$FAILED" = 0 ]; then echo "SMOKE PASSED"; else echo "SMOKE FAILED"; exit 1; fi
