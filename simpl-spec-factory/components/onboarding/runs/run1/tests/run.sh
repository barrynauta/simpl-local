#!/usr/bin/env bash
# Entry point of the Onboarding test suite.
#   ./run.sh api         default API scenarios          -> reports/api.json (behave JSON)
#   ./run.sh store-down  scenarios against the backend without its store (STORE_DOWN_API_URL)
#                                                        -> reports/store-down.json
#   ./run.sh load        load test for Q1, Q2 (Locust)   -> reports/load.json
#   ./run.sh ui          UI scenarios in a browser (Playwright), @manual excluded -> reports/ui.json
#                        (axe results per page in reports/ui-a11y.json, failure screenshots in reports/ui-shots/)
#   ./run.sh dry-run     parse every feature, check for undefined steps, no system needed
# Extra arguments go to behave (for example: ./run.sh api --tags=@D7).
# Exit code: 0 when the run itself worked (a report was written), whether scenarios
# pass or fail; 1 when the run could not be done (setup error, no report).
set -uo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$HERE"
MODE="${1:-api}"
[ $# -gt 0 ] && shift
REPORTS="$HERE/reports"
mkdir -p "$REPORTS"

PYTHON="${PYTHON:-python3}"

venv() {  # $1 = venv dir, $2 = requirements file
  local dir="$1" req="$2"
  if [ ! -x "$dir/bin/python" ] || [ "$req" -nt "$dir/.installed" ]; then
    "$PYTHON" -m venv "$dir" || return 1
    "$dir/bin/pip" install --quiet --disable-pip-version-check -r "$req" || return 1
    touch "$dir/.installed"
  fi
}

report_ok() {  # $1 = report file; valid JSON means the run worked
  [ -s "$1" ] && "$PYTHON" -c "import json,sys; json.load(open(sys.argv[1]))" "$1" 2>/dev/null
}

run_behave() {  # $1 = report name, rest = behave arguments; VENV/REQS select the virtualenv
  local name="$1"; shift
  local out="$REPORTS/$name.json"
  local vdir="${VENV:-$HERE/.venv}" reqs="${REQS:-$HERE/requirements.txt}"
  rm -f "$out"
  venv "$vdir" "$reqs" || { echo "setup of the virtualenv failed" >&2; exit 1; }
  "$vdir/bin/behave" --no-capture -f json.pretty -o "$out" -f progress "$@"
  local rc=$?
  if report_ok "$out"; then
    echo "behave exit code $rc; report: $out"
    exit 0
  fi
  echo "the run did not produce a report (behave exit code $rc)" >&2
  exit 1
}

case "$MODE" in
  api)
    run_behave api --tags=~@ui --tags=~@wip --tags=~@store-down "$@"
    ;;
  store-down)
    export SKIP_PURGE=1
    run_behave store-down --tags=@store-down --tags=~@wip "$@"
    ;;
  ui)
    # Own virtualenv with Playwright and axe; Chromium is installed on first use. Every scenario
    # opens a new browser context, and no storage state is ever loaded or saved, so each run
    # starts without stored browser sessions.
    export VENV="$HERE/.venv-ui" REQS="$HERE/requirements-ui.txt"
    venv "$VENV" "$REQS" || { echo "setup of the UI virtualenv failed" >&2; exit 1; }
    "$VENV/bin/python" -m playwright install chromium >/dev/null || { echo "Chromium install failed" >&2; exit 1; }
    rm -rf "$REPORTS/ui-shots" "$REPORTS/ui-a11y.json"
    run_behave ui --tags=@ui --tags=~@wip --tags=~@manual "$@"
    ;;
  dry-run)
    venv "$HERE/.venv" "$HERE/requirements.txt" || exit 1
    "$HERE/.venv/bin/behave" --dry-run -f progress --tags=~@ui "$@" | tail -4
    venv "$HERE/.venv-ui" "$HERE/requirements-ui.txt" || exit 1
    "$HERE/.venv-ui/bin/behave" --dry-run -f progress --tags=@ui "$@" | tail -4
    exit 0
    ;;
  load)
    venv "$HERE/.venv-load" "$HERE/requirements-load.txt" || { echo "setup of the load virtualenv failed" >&2; exit 1; }
    API="${API_URL:-http://localhost:8396}"
    rm -f "$REPORTS"/load-*.csv "$REPORTS/load.json"
    # Phase 1 (Q2 mix, Q1 per operation): 50 users, 20 requests per second in total, 10 minutes.
    LOAD_USERS="${LOAD_USERS:-50}" LOAD_RPS="${LOAD_RPS:-20}" \
      "$HERE/.venv-load/bin/locust" -f load/locustfile.py --headless --only-summary \
        --host "$API" --tags mix -u "${LOAD_USERS:-50}" -r "${LOAD_SPAWN_RATE:-10}" \
        -t "${LOAD_DURATION:-10m}" --csv "$REPORTS/load-mix" --exit-code-on-error 0
    # Phase 2 (Q1 upload target): 10 MiB uploads, 2 users at 1 request per second in total.
    LOAD_USERS="${LOAD_BIG_USERS:-2}" LOAD_RPS="${LOAD_BIG_RPS:-1}" \
      "$HERE/.venv-load/bin/locust" -f load/locustfile.py --headless --only-summary \
        --host "$API" --tags big -u "${LOAD_BIG_USERS:-2}" -r "${LOAD_BIG_USERS:-2}" \
        -t "${LOAD_BIG_DURATION:-2m}" --csv "$REPORTS/load-big" --exit-code-on-error 0
    "$HERE/.venv-load/bin/python" load/summarise.py "$REPORTS" "$REPORTS/load-mix" "$REPORTS/load-big" || exit 1
    [ -s "$REPORTS/load.json" ] && exit 0
    exit 1
    ;;
  *)
    echo "usage: $0 api|store-down|load|ui|dry-run [behave arguments]" >&2
    exit 2
    ;;
esac
