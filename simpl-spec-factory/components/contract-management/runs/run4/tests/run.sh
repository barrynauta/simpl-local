#!/usr/bin/env bash
# Usage: ./run.sh api | store-down | load
# Every mode writes reports/<mode>.json and exits 0 when the run itself worked.
# A failing scenario does not change the exit code. Read the JSON for the verdict.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
mkdir -p reports
VENV="${VENV_DIR:-.venv}"
if [ ! -x "$VENV/bin/python" ]; then
  python3 -m venv "$VENV" || { echo "cannot create the virtualenv" >&2; exit 2; }
  "$VENV/bin/pip" install --quiet --upgrade pip
  "$VENV/bin/pip" install --quiet -r requirements.txt || { echo "cannot install the libraries" >&2; exit 2; }
fi
export PYTHONPATH=".${PYTHONPATH:+:$PYTHONPATH}"
export LOAD_USERS="${LOAD_USERS:-50}"
export RUN_ID="${RUN_ID:-$(date +%s)}"

case "$MODE" in
  api)
    "$VENV/bin/behave" features --no-capture --no-skipped \
      --tags='not @wip and not @store-down' \
      -f json -o reports/api.json -f progress ${BEHAVE_ARGS:-}
    rc=$?
    ;;
  store-down)
    "$VENV/bin/behave" features --no-capture --no-skipped \
      --tags='@store-down and not @wip' \
      -f json -o reports/store-down.json -f progress ${BEHAVE_ARGS:-}
    rc=$?
    ;;
  load)
    "$VENV/bin/locust" -f load/locustfile.py --headless \
      --users "${LOAD_USERS:-50}" --spawn-rate "${LOAD_SPAWN_RATE:-10}" \
      --run-time "${LOAD_DURATION:-10m}" --only-summary
    rc=$?
    [ -f reports/load.json ] || { echo "the load run wrote no report" >&2; exit 2; }
    ;;
  *)
    echo "unknown mode '$MODE'. Use: api | store-down | load" >&2
    exit 2
    ;;
esac
# behave exits 1 when scenarios fail. That is a test result, not a broken run.
# It exits 2 or more when the run itself broke (no features, bad config).
if [ "$MODE" != "load" ] && [ "$rc" -le 1 ] && [ -s "reports/$MODE.json" ]; then exit 0; fi
if [ "$MODE" = "load" ] && [ "$rc" -le 1 ]; then exit 0; fi
exit "$rc"
