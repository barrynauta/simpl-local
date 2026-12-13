#!/usr/bin/env bash
# One entry point for the orchestrator.
#   ./run.sh api         default API scenarios           -> reports/api.json
#   ./run.sh store-down  scenarios against STORE_DOWN_API_URL -> reports/store-down.json
#   ./run.sh load        load test (none: no Q decision)  -> reports/load.json
#   ./run.sh ui          UI scenarios in a browser (Playwright) -> reports/ui.json, reports/a11y.json
#   ./run.sh dry         parse check, no system needed    -> reports/dry.json
#   ./run.sh stubs       validate the neighbour stubs against their contracts
# Exit 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
shift || true
mkdir -p reports

if [ ! -x .venv/bin/behave ] || ! .venv/bin/python -c "import behave, requests, rdflib, jsonschema, yaml" 2>/dev/null; then
  python3 -m venv .venv || { echo "cannot create virtualenv"; exit 2; }
  .venv/bin/pip install -q --disable-pip-version-check -r requirements.txt || { echo "pip install failed"; exit 2; }
fi

# Defaults from input/build.yaml; any of them can be overridden from the environment.
export API_URL="${API_URL:-http://localhost:8296/v1}"
export TOKEN_URL="${TOKEN_URL:-http://localhost:8293/realms/simpl/protocol/openid-connect/token}"
export TOKEN_CLIENT="${TOKEN_CLIENT:-schema-tests}"
export MAIL_API_URL="${MAIL_API_URL:-http://localhost:8295/api/v1}"
export WEBHOOK_RECEIVER_PORT="${WEBHOOK_RECEIVER_PORT:-8298}"
export WEBHOOK_RECEIVER_URL_FROM_STACK="${WEBHOOK_RECEIVER_URL_FROM_STACK:-http://host.docker.internal:8298}"
export STORE_DOWN_API_URL="${STORE_DOWN_API_URL:-http://localhost:8299/v1}"
export UI_URL="${UI_URL:-http://localhost:4533}"
# Operator, 13 Dec 2026: the internal namespace of the build (stack: INTERNAL_VOCABULARY_BASE of docker-compose.yml), local terms under /content/
export INTERNAL_VOCABULARY_BASE="${INTERNAL_VOCABULARY_BASE:-https://authority.example/vocabulary-manager/content/}"

run_behave() {
  local out="$1"; shift
  rm -f "$out"
  .venv/bin/behave --no-capture --format=progress --format=json --outfile=/dev/stdout --outfile="$out" "$@" features
  local rc=$?
  if [ -s "$out" ]; then
    echo "behave exit code $rc; report $out"
    return 0
  fi
  echo "behave did not write $out (exit code $rc)"
  return 2
}

case "$MODE" in
  api)
    run_behave reports/api.json --tags=~@ui --tags=~@wip --tags=~@store_down "$@"
    ;;
  store-down)
    export FIXTURE_PRECHECK=0
    run_behave reports/store-down.json --tags=@store_down --tags=~@wip "$@"
    ;;
  ui)
    if ! .venv/bin/python -c "import playwright, axe_playwright_python" 2>/dev/null; then
      .venv/bin/pip install -q --disable-pip-version-check -r requirements-ui.txt || { echo "pip install failed"; exit 2; }
    fi
    .venv/bin/python -m playwright install chromium >/dev/null || { echo "playwright browser install failed"; exit 2; }
    # Every scenario opens a new browser context: no stored cookies, storage or sessions.
    rm -rf reports/ui-screenshots reports/a11y.json
    run_behave reports/ui.json --tags=@ui --tags=~@wip --tags=~@manual "$@"
    ;;
  dry)
    run_behave reports/dry.json --dry-run --tags=~@ui "$@"
    ;;
  stubs)
    .venv/bin/python stubs/validate_stubs.py
    ;;
  load)
    # No Q decision gives a response time or throughput target (COVERAGE.md, NFR-03/NFR-13).
    printf '{"skipped": true, "reason": "no Q decision with a response time or throughput target; see COVERAGE.md"}\n' > reports/load.json
    echo "no load test: see COVERAGE.md"
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load|dry|stubs [behave options]"; exit 2
    ;;
esac
