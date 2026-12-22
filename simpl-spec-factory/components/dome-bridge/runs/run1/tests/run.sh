#!/usr/bin/env bash
# The one entry point: ./run.sh api | store-down | load | ui
# Exits 0 when the run itself worked, whether scenarios pass or fail.
set -euo pipefail
cd "$(dirname "$0")"
mode="${1:-api}"

if [ ! -x .venv/bin/behave ] || [ requirements.txt -nt .venv/.installed ]; then
  python3 -m venv .venv
  ./.venv/bin/pip install -q -r requirements.txt
  touch .venv/.installed
fi
mkdir -p reports
export PYTHONPATH="$PWD/lib"

# The stack script of the build, if it is where the run layout puts it (only for the quick-search restart, E8).
if [ -z "${STACK_SCRIPT:-}" ]; then
  for candidate in ../../build/stack.sh ../../build/work/stack.sh; do
    if [ -f "$candidate" ]; then export STACK_SCRIPT="$(cd "$(dirname "$candidate")" && pwd)/stack.sh"; break; fi
  done
fi

behave_pass() {  # name, tag expression, extra args
  local out="reports/.$1.json"
  rm -f "$out"
  ./.venv/bin/behave --no-capture --tags="$2" -f json -o "$out" -f progress3 -o "reports/.$1.txt" \
    --no-color "${@:3}" > "reports/.$1.log" 2>&1 || true
  cat "reports/.$1.txt" 2>/dev/null || true
  # A run that did not start or died leaves no valid JSON.
  ./.venv/bin/python -c 'import json,sys; json.load(open(sys.argv[1]))' "$out" || { cat "reports/.$1.log"; return 1; }
  if grep -q "HOOK-ERROR in before_all" "reports/.$1.log"; then cat "reports/.$1.log"; return 1; fi
}

common="not @wip and not @ui and not @store_down"
case "$mode" in
  api)
    # E5: scenarios that need "no onboarding" first, then the first request, then the rest.
    behave_pass api1 "$common and @no_onboarding"
    behave_pass api2 "$common and @first_onboarding"
    behave_pass api3 "$common and not @no_onboarding and not @first_onboarding"
    ./.venv/bin/python tools/merge_reports.py reports/api.json reports/.api1.json reports/.api2.json reports/.api3.json
    ;;
  store-down)
    behave_pass down "@store_down and not @wip" -D mode=store_down
    ./.venv/bin/python tools/merge_reports.py reports/store-down.json reports/.down.json
    ;;
  ui)
    # No UI in this build (build.yaml): every @ui scenario is @manual, so all are reported as skipped.
    # No browser is started, so no stored browser session exists.
    rm -f reports/ui.json
    behave_pass uipass "@ui and not @wip and not @manual" -D mode=ui \
      features/specified/DOME-2[0-3].feature features/ui_a11y.feature
    ./.venv/bin/python tools/merge_reports.py reports/ui.json reports/.uipass.json
    ;;
  load)
    rm -f reports/load.json
    ./.venv/bin/locust -f load/locustfile.py --headless -u "${LOAD_USERS:-10}" -r "${LOAD_USERS:-10}" \
      -t "${LOAD_TIME:-2m}" --only-summary > reports/load.log 2>&1 || true
    test -s reports/load.json || { cat reports/load.log; exit 1; }
    ;;
  *)
    echo "usage: ./run.sh api|store-down|load|ui" >&2
    exit 2
    ;;
esac
