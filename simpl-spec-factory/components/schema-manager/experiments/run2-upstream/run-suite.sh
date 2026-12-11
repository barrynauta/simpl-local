#!/bin/bash
# Run 2's API suite, unchanged, against upstream schema-manager-be 1.0.2 (port 8085, no /v1 prefix).
# Tokens come from the build's Keycloak (upstream only decodes them). Two passes: the suite's own
# fixtures, then the same with the three resource description files replaced by the bridge files
# (upstream sample + the two default properties, ../swap/make_bridge.sh).
set -uo pipefail
D=$(cd "$(dirname "$0")" && pwd); cd "$D/suite"
export API_URL=http://localhost:8085 TOKEN_URL=http://localhost:8293/realms/simpl/protocol/openid-connect/token
./run.sh api >/dev/null 2>&1; cp reports/api.json "$D/results/upstream-own-fixtures.json"
SCHEMA_FIXTURES_DIR="$D/fixtures-bridge" ./run.sh api >/dev/null 2>&1; cp reports/api.json "$D/results/upstream-bridge-fixtures.json"
API_URL=http://localhost:8296/v1 SCHEMA_FIXTURES_DIR="$D/fixtures-bridge" ./run.sh api >/dev/null 2>&1; cp reports/api.json "$D/results/build-bridge-fixtures.json"
echo done
