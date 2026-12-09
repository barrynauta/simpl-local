#!/usr/bin/env bash
# Runs the Onboarding black-box suite. Modes:
#   api         every runnable API scenario (not @ui, not @wip, not @store_down)
#   store-down  the scenarios against the backend whose store is down (@store_down, not @wip)
#   ui          the browser scenarios (@ui, not @wip, not @manual) in headless Chromium (Playwright); every scenario
#               starts a new browser context without stored sessions; axe results go to reports/a11y/, failure
#               snapshots to reports/ui-artifacts/
#   load        no load test (Q1 to Q8 dropped): writes a note to reports/load.json
#   dry-run     parses every feature and reports undefined steps; needs no running system
# Behave JSON goes to reports/<mode>.json. The exit code is 0 when the run itself worked, even if scenarios
# failed; it is non-zero only when the suite could not run (setup error, parse error, undefined steps).
set -euo pipefail
cd "$(dirname "$0")"
MODE="${1:-api}"
shift || true
mkdir -p reports

PY="${PYTHON:-python3}"
if [ ! -x .venv/bin/behave ]; then
  "$PY" -m venv .venv
  .venv/bin/pip install --quiet --upgrade pip
  .venv/bin/pip install --quiet -r requirements.txt
fi

run_behave() {
  local out="$1"; shift
  set +e
  .venv/bin/behave --no-capture -f json.pretty -o "reports/${out}.json" -f progress "$@" features
  local rc=$?
  set -e
  # behave exits 1 when scenarios fail; that still counts as a completed run.
  if [ -s "reports/${out}.json" ] && [ "$rc" -le 1 ]; then return 0; fi
  echo "run.sh: behave did not complete (exit $rc)" >&2
  return "$rc"
}

case "$MODE" in
  api)
    run_behave api --tags="not @ui and not @wip and not @store_down and not @manual" "$@" ;;
  store-down)
    run_behave store-down --tags="@store_down and not @wip" "$@" ;;
  ui)
    if ! .venv/bin/python -c "import playwright, axe_playwright_python" 2>/dev/null; then
      .venv/bin/pip install --quiet -r requirements.txt
    fi
    .venv/bin/python -m playwright install chromium >/dev/null
    rm -rf reports/ui-artifacts reports/a11y
    run_behave ui --tags="@ui and not @wip and not @manual" "$@" ;;
  load)
    cat > reports/load.json <<'JSON'
{"mode": "load", "run": false, "reason": "No load test: all quality targets Q1 to Q8 are dropped (journal O42), so no decision sets a target. See load/README.md and COVERAGE.md."}
JSON
    echo "run.sh: no load test, note written to reports/load.json" ;;
  dry-run)
    .venv/bin/behave --dry-run -f json -o reports/dry-run.json -f progress features "$@"
    .venv/bin/python tools/check_coverage.py
    .venv/bin/python tools/check_stubs.py
    .venv/bin/python tools/check_ui_steps.py ;;
  *)
    echo "usage: ./run.sh [api|store-down|ui|load|dry-run] [extra behave arguments]" >&2
    exit 2 ;;
esac
