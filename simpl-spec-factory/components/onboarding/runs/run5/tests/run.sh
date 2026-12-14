#!/usr/bin/env bash
# The one entry point of the orchestrator.
#   ./run.sh api         default API scenarios (not @ui, not @wip, not @store_down)   -> reports/api.json
#   ./run.sh store-down  scenarios against the backend without its store (@store_down) -> reports/store-down.json
#   ./run.sh ui          UI scenarios in a browser (@ui, not @wip, not @manual)        -> reports/ui.json
#   ./run.sh load        load test (none: no quality target is live, see COVERAGE.md)   -> reports/load.json
#   ./run.sh check       dry run of every feature (parse, undefined steps) and the stub contract check
# Exits 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
shift || true
VENV=".venv"
mkdir -p reports

if [ ! -x "$VENV/bin/behave" ]; then
  python3 -m venv "$VENV" || { echo "cannot create the virtualenv"; exit 2; }
  "$VENV/bin/pip" install -q --upgrade pip >/dev/null 2>&1
  "$VENV/bin/pip" install -q -r requirements.txt || { echo "cannot install requirements"; exit 2; }
fi
BEHAVE="$VENV/bin/behave"
PY="$VENV/bin/python"

run_behave() {  # $1 = report name, rest = behave arguments
  local report="$1"; shift
  "$BEHAVE" --no-capture --format json.pretty --outfile "reports/${report}.json" \
            --format progress "$@" features
  local rc=$?
  # behave: 0 all passed, 1 some failed; anything else means the run itself broke
  if [ $rc -le 1 ] && [ -s "reports/${report}.json" ]; then return 0; fi
  return $rc
}

case "$MODE" in
  api)
    run_behave api --tags="not @ui" --tags="not @wip" --tags="not @store_down" "$@"
    ;;
  store-down)
    run_behave store-down --tags="@store_down" --tags="not @wip" "$@"
    ;;
  ui)
    # Playwright's Chromium; every scenario opens a new browser context (no stored session, see lib/onb/ui.py)
    "$PY" -m playwright install chromium >/dev/null 2>&1 || { echo "cannot install the Playwright browser"; exit 2; }
    rm -rf reports/ui-failures reports/a11y
    run_behave ui --tags="@ui" --tags="not @wip" --tags="not @manual" "$@"
    ;;
  load)
    "$PY" load/run_load.py
    ;;
  check)
    "$PY" -c "import sys; sys.path.insert(0,'lib'); from onb import stubs; p=stubs.validate_canned(); print('stub contract check:', 'OK' if not p else p); sys.exit(1 if p else 0)" || exit 1
    "$BEHAVE" --dry-run --format json --outfile reports/dry-run.json --tags="not @ui" features >/dev/null \
      || [ -s reports/dry-run.json ] || { echo "dry run broke (parse error or ambiguous step)"; exit 1; }
    "$PY" tools/dry_check.py reports/dry-run.json || exit 1
    # @ui scenarios (step 60): no undefined steps either, @manual and @wip left out
    "$BEHAVE" --dry-run --format json --outfile reports/dry-run-ui.json --tags="@ui" --tags="not @wip" --tags="not @manual" features >/dev/null \
      || [ -s reports/dry-run-ui.json ] || { echo "UI dry run broke (parse error or ambiguous step)"; exit 1; }
    "$PY" tools/dry_check.py reports/dry-run-ui.json --ui || exit 1
    "$BEHAVE" --dry-run --format null features >/dev/null 2>reports/parse-all.err
    if grep -qiE "ParserError|parse error|syntax|AmbiguousStep" reports/parse-all.err; then
      cat reports/parse-all.err; exit 1
    fi
    echo "parse of all features (with @ui): OK"
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load|check"; exit 2
    ;;
esac
