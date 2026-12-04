#!/usr/bin/env bash
# Runs the black-box suite. Modes:
#   api         behave, every scenario except @ui, @wip and @store_down  -> reports/api.json
#   store-down  behave, only @store_down, against STORE_DOWN_API_URL     -> reports/store-down.json
#   load        seed (D76) and Locust (Q1, Q2, Q5)                       -> reports/load.json
#   ui          behave, @ui scenarios in a browser (Playwright), no @manual -> reports/ui.json
#               every scenario starts in a new browser context: no stored session
# Exit code 0 means the run itself worked (the report was written); test failures are in
# the report, not in the exit code. Configuration only through environment variables
# (see README.md). The venv is created in .venv on first use.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
mkdir -p reports

if [ ! -x .venv/bin/python ]; then
  python3 -m venv .venv || { echo "run.sh: cannot create the venv" >&2; exit 2; }
  .venv/bin/pip install --quiet --disable-pip-version-check -r requirements.txt \
    || { echo "run.sh: cannot install requirements" >&2; exit 2; }
fi
PY=.venv/bin/python

run_behave() {
  local report="$1"; shift
  rm -f "$report"
  "$PY" -m behave "$@" --no-capture --format json.pretty --outfile "$report" --format progress
  local rc=$?
  # behave exits 1 when scenarios fail; that is a test result, not a broken run.
  if [ -s "$report" ] && "$PY" -c "import json,sys; json.load(open(sys.argv[1]))" "$report" 2>/dev/null; then
    return 0
  fi
  echo "run.sh: behave did not produce $report (exit $rc)" >&2
  return 2
}

case "$MODE" in
  api)
    # @logs scenarios run here too; they read LOG_COMMAND and skip when it is not set.
    run_behave reports/api.json --tags=-ui --tags=-wip --tags=-store_down
    ;;
  store-down)
    : "${STORE_DOWN_API_URL:=http://localhost:8399}"
    export STORE_DOWN_API_URL SKIP_PRECLEAN=1
    run_behave reports/store-down.json --tags=store_down
    ;;
  ui)
    # Browser steps (step 60). Chromium comes from Playwright; installed once into the
    # user cache. Each scenario opens a new browser context (no stored cookies,
    # storage or sessions); no storage state file is ever read or written.
    "$PY" -m playwright install chromium >/dev/null 2>&1 \
      || { echo "run.sh: cannot install the Playwright browser" >&2; exit 2; }
    : "${UI_URL:=http://localhost:4633}"
    : "${EIDAS_OFF_UI_URL:=http://localhost:4634}"
    export UI_URL EIDAS_OFF_UI_URL
    rm -rf reports/ui-shots reports/a11y
    run_behave reports/ui.json --tags=ui --tags=-manual --tags=-wip
    ;;
  load)
    rm -f reports/load.json
    "$PY" load/seed.py || { echo "run.sh: seeding failed" >&2; exit 2; }
    USERS="${LOAD_USERS:-50}"
    DURATION="${LOAD_DURATION:-10m}"
    "$PY" -m locust -f load/locustfile.py --headless ThroughputUser \
      -u "$USERS" -r "${LOAD_SPAWN_RATE:-5}" -t "$DURATION" --only-summary \
      || echo "run.sh: throughput run reported failures (see reports/load.json)"
    "$PY" -m locust -f load/locustfile.py --headless BigUploadUser \
      -u 1 -r 1 -t "${LOAD_UPLOAD_DURATION:-1m}" --only-summary \
      || echo "run.sh: upload run reported failures (see reports/load.json)"
    [ -s reports/load.json ] || { echo "run.sh: no load report written" >&2; exit 2; }
    ;;
  *)
    echo "usage: $0 [api|store-down|load|ui]" >&2
    exit 2
    ;;
esac
exit $?
