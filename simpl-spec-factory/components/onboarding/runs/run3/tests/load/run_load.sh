#!/usr/bin/env bash
# Load test (Q1, Q2, Q5, D76, NFR-03). Called by ./run.sh load. Writes reports/load.json.
#   LOAD_DURATION   run time (default 10m, Q2); use 30s for a quick check
#   LOAD_USERS      concurrent users (default 50, Q5)
#   LOAD_RPS        target requests per second (default 20, Q2)
#   LOAD_SEED_COUNT seeded requests (default 10000, Q1 and D76)
#   LOAD_PSQL       psql command into the component's database (build profile)
# Exits 0 when the run itself worked, whether the targets are met or not.
set -u
cd "$(dirname "$0")/.."
DURATION="${LOAD_DURATION:-10m}"
USERS="${LOAD_USERS:-50}"
RPS="${LOAD_RPS:-20}"
SEED_COUNT="${LOAD_SEED_COUNT:-10000}"
PSQL="${LOAD_PSQL:-docker exec -i ob-factory-run3-postgres-1 psql -U onboarding -d onboarding -At}"
PY=.venv/bin/python
mkdir -p reports
rm -f reports/load.json reports/load_stats.csv reports/load-upload10.json

to_seconds() {
  local v="$1"
  case "$v" in
    *h) echo $(( ${v%h} * 3600 ));;
    *m) echo $(( ${v%m} * 60 ));;
    *s) echo "${v%s}";;
    *) echo "$v";;
  esac
}

SRC=$($PY load/setup_load.py setup | tail -1) || { echo "load set-up failed" >&2; exit 2; }
TAG=$($PY -c "import json;print(json.load(open('reports/load-setup.json'))['tag'])")
echo "seeding $SEED_COUNT clones of $SRC (tag $TAG)"
$PSQL -v src="$SRC" -v tag="$TAG" -v n="$SEED_COUNT" < load/seed.sql || { echo "seed failed" >&2; $PY load/setup_load.py cleanup; exit 2; }
# D15/D76: the clones must belong to nobody (review SR-29)
if ! $PY load/setup_load.py check; then
  $PSQL -v tag="$TAG" < load/unseed.sql; $PY load/setup_load.py cleanup; exit 2
fi

# Q1: stubs answer in 100 ms (review SR-27); reset after the run
STUBS="${STUBS_URL:-http://localhost:8390}"
export LOAD_STUB_DELAY_MS="${LOAD_STUB_DELAY_MS:-100}"
curl -s -X POST "$STUBS/__admin/settings" -H 'Content-Type: application/json' \
  -d "{\"fixedDelay\": $LOAD_STUB_DELAY_MS}" >/dev/null || echo "could not set the stub delay" >&2

.venv/bin/locust -f load/locustfile.py --headless --host "${API_URL:-http://localhost:8396}" \
  -u "$USERS" -r "$USERS" -t "$DURATION" --csv reports/load --only-summary --exit-code-on-error 0
RC=$?
curl -s -X POST "$STUBS/__admin/settings" -H 'Content-Type: application/json' -d '{"fixedDelay": 0}' >/dev/null

$PY load/setup_load.py upload10 || echo "10 MiB upload sample failed" >&2
$PSQL -v tag="$TAG" < load/unseed.sql || echo "unseed failed" >&2
$PY load/setup_load.py cleanup || echo "clean-up failed" >&2

if [ -s reports/load_stats.csv ]; then
  $PY load/report.py "$(to_seconds "$DURATION")" "$RPS"
  exit 0
fi
echo "locust wrote no statistics (rc $RC)" >&2
exit 2
