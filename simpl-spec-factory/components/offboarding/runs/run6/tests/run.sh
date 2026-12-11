#!/usr/bin/env bash
# One entry point: ./run.sh api | ui | store-down | load | check
# Each mode writes JSON to reports/<mode>.json, sets up its own virtualenv on first use and exits 0 when the run itself worked.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"
mkdir -p reports
VENV=".venv"
if [ ! -x "$VENV/bin/python" ]; then
  python3 -m venv "$VENV" >/dev/null 2>&1 || { echo "cannot create a virtualenv" >&2; exit 2; }
  "$VENV/bin/pip" -q install --upgrade pip >/dev/null 2>&1
  "$VENV/bin/pip" -q install -r requirements.txt >/dev/null 2>&1 || { echo "pip install failed" >&2; exit 2; }
fi
PY="$VENV/bin/python"
EXTRA_TAGS=()
if [ "${SKIP_SLOW:-0}" = "1" ]; then EXTRA_TAGS+=(--tags=~@slow); fi
case "$MODE" in
  api)
    "$VENV/bin/behave" --no-capture --tags=~@wip --tags=~@ui --tags=~@store-down ${EXTRA_TAGS[@]+"${EXTRA_TAGS[@]}"} \
      --format json --outfile reports/api.json --format progress "${@:2}" features
    ;;
  ui)
    # Browser scenarios (@ui, @a11y). Every scenario opens a fresh browser context: no stored sessions.
    if [ ! -d "${PLAYWRIGHT_BROWSERS_PATH:-$HOME/Library/Caches/ms-playwright}" ] && [ ! -d "$HOME/.cache/ms-playwright" ]; then
      "$VENV/bin/playwright" install chromium >/dev/null 2>&1
    fi
    "$VENV/bin/behave" --no-capture --tags=@ui --tags=~@wip --tags=~@manual ${EXTRA_TAGS[@]+"${EXTRA_TAGS[@]}"} \
      --format json --outfile reports/ui.json --format progress "${@:2}" features
    ;;
  store-down)
    "$VENV/bin/behave" --no-capture --tags=@store-down --tags=~@wip \
      --format json --outfile reports/store-down.json --format progress "${@:2}" features
    ;;
  check)
    "$PY" tools/check_stubs.py && "$VENV/bin/behave" --dry-run --tags=~@wip features
    ;;
  load)
    LOAD_DURATION="${LOAD_DURATION:-10m}"
    LOAD_USERS="${LOAD_USERS:-5}"
    "$VENV/bin/locust" -f load/locustfile.py --headless -u "$LOAD_USERS" -r "$LOAD_USERS" -t "$LOAD_DURATION" \
      --csv reports/load --only-summary > reports/load.log 2>&1
    "$PY" load/report.py reports/load_stats.csv reports/load.json
    ;;
  *)
    echo "usage: ./run.sh api|ui|store-down|load|check" >&2
    exit 2
    ;;
esac
exit 0
