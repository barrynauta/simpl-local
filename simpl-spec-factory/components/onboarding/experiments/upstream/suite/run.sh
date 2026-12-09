#!/usr/bin/env bash
# The one entry point of the suite.
#   ./run.sh api         default API scenarios          -> reports/api.json
#   ./run.sh store-down  scenarios against a backend without its store (STORE_DOWN_API_URL)
#                                                       -> reports/store-down.json
#   ./run.sh ui          UI scenarios (@ui), Playwright  -> reports/ui.json
#   ./run.sh load        load test (Q1, Q2, D76)        -> reports/load.json
#   ./run.sh dry         behave --dry-run of every scenario (parse check, no system needed)
# Exits 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
shift || true
mkdir -p reports

if [ ! -x .venv/bin/behave ] || [ ! -x .venv/bin/locust ] || ! .venv/bin/python -c "import playwright, axe_playwright_python" 2>/dev/null; then
  [ -x .venv/bin/python ] || python3 -m venv .venv || exit 2
  .venv/bin/pip install -q --upgrade pip >/dev/null 2>&1
  .venv/bin/pip install -q -r requirements.txt || exit 2
fi

run_behave() {
  local out="$1"; shift
  .venv/bin/behave --no-capture --format json.pretty --outfile "$out" --format progress "$@" features
  local rc=$?
  # behave answers 1 when scenarios fail: that is a finished run. Anything else is a broken run.
  if [ $rc -le 1 ] && [ -s "$out" ]; then return 0; fi
  return $rc
}

case "$MODE" in
  api)
    run_behave reports/api.json --tags="not @wip and not @ui and not @store-down" "$@"
    ;;
  store-down)
    run_behave reports/store-down.json --tags="@store-down and not @wip and not @ui" "$@"
    ;;
  ui)
    # Every run starts without stored browser sessions: each scenario opens a new browser
    # context and no storage state is loaded or saved (see obtest/ui.py).
    .venv/bin/python -m playwright install chromium >/dev/null 2>&1 || exit 2
    run_behave reports/ui.json -D ui=1 --tags="@ui and not @wip and not @manual" "$@"
    ;;
  load)
    exec bash load/run_load.sh "$@"
    ;;
  dry)
    .venv/bin/behave --dry-run --format progress features "$@"
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load|dry" >&2
    exit 2
    ;;
esac
