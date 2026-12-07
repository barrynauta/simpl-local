#!/usr/bin/env bash
# One entry point for the orchestrator.
#   ./run.sh api         default API scenarios           -> reports/api.json (behave JSON)
#   ./run.sh store-down  scenarios needing STORE_DOWN_API_URL -> reports/store-down.json
#   ./run.sh load        load test of Q101/Q102 (Locust) -> reports/load.json
#   ./run.sh dry-run     parse check, no system needed   -> reports/dry-run.json
#   ./run.sh ui          UI scenarios in a browser (Playwright, fresh context per scenario) -> reports/ui.json
# Exits 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
mkdir -p reports
VENV=".venv"
if [ ! -x "$VENV/bin/behave" ] || [ ! -x "$VENV/bin/locust" ] || ! "$VENV/bin/python" -c "import playwright, axe_playwright_python" 2>/dev/null; then
  python3 -m venv "$VENV" || { echo "cannot create virtualenv" >&2; exit 2; }
  "$VENV/bin/pip" install -q --upgrade pip >/dev/null 2>&1
  "$VENV/bin/pip" install -q -r requirements.txt || { echo "pip install failed" >&2; exit 2; }
fi

run_behave() {
  local out="$1"; shift
  "$VENV/bin/behave" --no-capture --format=json.pretty --outfile="reports/$out.json" --format=progress "$@" features
  local rc=$?
  if [ "$rc" -eq 0 ] || [ "$rc" -eq 1 ]; then return 0; fi
  echo "behave ended with exit code $rc" >&2
  return 2
}

case "$MODE" in
  api)
    run_behave api --tags="not @ui and not @wip and not @store-down"
    ;;
  ui)
    # Chromium for Playwright (no-op when present). Each scenario starts in a new browser context without stored
    # state, so no session of an earlier scenario or run is reused.
    "$VENV/bin/python" -m playwright install chromium >/dev/null 2>&1 || { echo "playwright browser install failed" >&2; exit 2; }
    rm -rf reports/a11y
    run_behave ui --tags="@ui and not @wip and not @manual"
    ;;
  store-down)
    run_behave store-down --tags="@store-down and not @wip and not @ui"
    ;;
  dry-run)
    run_behave dry-run --dry-run
    ;;
  load)
    "$VENV/bin/python" load/run_load.py
    rc=$?
    [ "$rc" -eq 0 ] || { echo "load run failed ($rc)" >&2; exit 2; }
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load|dry-run" >&2
    exit 2
    ;;
esac
