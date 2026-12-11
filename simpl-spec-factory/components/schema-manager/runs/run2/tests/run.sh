#!/usr/bin/env bash
# One entry point for the orchestrator.
#   ./run.sh api         default API scenarios          -> reports/api.json
#   ./run.sh store-down  scenarios against STORE_DOWN_API_URL -> reports/store-down.json
#   ./run.sh load        load test (none: no Q decision) -> reports/load.json
#   ./run.sh ui          @ui browser scenarios (Playwright) -> reports/ui.json
#   ./run.sh dry-run     parse every feature, report undefined steps (no system needed)
# Exits 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
shift || true
mkdir -p reports

# Defaults of input/build.yaml; every one can be overridden from the environment.
export API_URL="${API_URL:-http://localhost:8296/v1}"
export TOKEN_URL="${TOKEN_URL:-http://localhost:8293/realms/simpl/protocol/openid-connect/token}"
export TOKEN_CLIENT="${TOKEN_CLIENT:-schema-tests}"
export MAIL_API_URL="${MAIL_API_URL:-http://localhost:8295/api/v1}"
export WEBHOOK_RECEIVER_PORT="${WEBHOOK_RECEIVER_PORT:-8298}"
export WEBHOOK_RECEIVER_URL_FROM_STACK="${WEBHOOK_RECEIVER_URL_FROM_STACK:-http://host.docker.internal:8298}"
export STORE_DOWN_API_URL="${STORE_DOWN_API_URL:-http://localhost:8299/v1}"
export UI_URL="${UI_URL:-http://localhost:4533}"

VENV=.venv
if [ ! -x "$VENV/bin/behave" ]; then
  python3 -m venv "$VENV" || { echo "could not create the virtualenv"; exit 2; }
  "$VENV/bin/pip" install -q -r requirements.txt || { echo "could not install requirements"; exit 2; }
fi
if ! "$VENV/bin/python" -c "import playwright, axe_playwright_python" 2>/dev/null; then
  "$VENV/bin/pip" install -q -r requirements.txt || { echo "could not install requirements"; exit 2; }
fi

run_behave() {
  local report="$1"; shift
  rm -f "$report"
  "$VENV/bin/behave" features --no-capture --format json.pretty --outfile "$report" \
    --format progress "$@"
  local rc=$?
  if [ -s "$report" ] && "$VENV/bin/python" -c "import json,sys; json.load(open(sys.argv[1]))" "$report" 2>/dev/null; then
    exit 0
  fi
  echo "behave did not produce a valid report (exit $rc)"
  exit 2
}

case "$MODE" in
  api)
    run_behave reports/api.json --tags="not @ui and not @wip and not @store-down" "$@"
    ;;
  store-down)
    run_behave reports/store-down.json --tags="@store-down and not @wip" "$@"
    ;;
  ui)
    # Browser scenarios. Playwright launches a new Chromium for the run and a new browser context
    # per scenario, never from a stored state: no cookies, storage or identity provider session
    # survive from an earlier run or scenario. Every scenario logs in through the login page.
    "$VENV/bin/playwright" install chromium >/dev/null 2>&1 || { echo "could not install Chromium for Playwright"; exit 2; }
    rm -rf reports/ui-screens reports/a11y
    run_behave reports/ui.json --tags="@ui and not @wip and not @manual" "$@"
    ;;
  load)
    # No Q decision gives a response time or throughput target (see COVERAGE.md), so there is
    # no load test. The report says so, for step 70.
    printf '{"skipped": true, "reason": "no Q decision with a response time or throughput target", "operations": {}}\n' > reports/load.json
    exit 0
    ;;
  dry-run)
    # Judged on undefined steps and parse errors only: behave 1.3 labels features that hold
    # Scenario Outlines as "failed" in a dry run even when no scenario failed.
    OUT="$("$VENV/bin/behave" features --dry-run --format null "$@" 2>&1)"
    echo "$OUT" | tail -5
    if echo "$OUT" | grep -Eq "[1-9][0-9]* undefined|ParserError|Traceback"; then exit 1; fi
    exit 0
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load|dry-run [behave options]"
    exit 2
    ;;
esac
