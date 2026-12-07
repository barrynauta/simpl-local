#!/usr/bin/env bash
# Runs the black-box suite of the Offboarding component.
# Usage: bash run.sh api | store-down | load | ui
# Each mode makes its own virtualenv under .venvs/<mode>, writes its JSON report to reports/<mode>.json and always exits 0.
# The stack must be running (bash stack.sh up). This script never starts or stops it.
set -u
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$HERE" || exit 0
MODE="${1:-api}"
mkdir -p reports .venvs

PY="${PYTHON:-python3}"
VENV=".venvs/$MODE"
REQ="requirements.txt"
[ "$MODE" = "load" ] && REQ="requirements-load.txt"
[ "$MODE" = "ui" ] && REQ="requirements-ui.txt"

if [ ! -x "$VENV/bin/python" ]; then
  "$PY" -m venv "$VENV" || { echo "could not create the virtualenv $VENV"; exit 0; }
fi
"$VENV/bin/python" -m pip install --quiet --disable-pip-version-check -r "$REQ" || echo "pip install failed, trying to run with what is installed"
export PYTHONPATH="$HERE${PYTHONPATH:+:$PYTHONPATH}"

case "$MODE" in
  api)
    "$VENV/bin/python" -m behave features \
      --tags='~@wip' --tags='~@store-down' --tags='~@ui' \
      --no-skipped -f json.pretty -o reports/api.json -f progress
    ;;
  store-down)
    "$VENV/bin/python" -m behave features \
      --tags='@store-down' --tags='~@wip' \
      --no-skipped -f json.pretty -o reports/store-down.json -f progress
    ;;
  ui)
    # Browser scenarios (@ui, with the accessibility scenarios @a11y). Every scenario starts a new browser context, so no
    # browser session is stored between scenarios or runs. @manual scenarios are left out. UI_URL defaults to http://localhost:4733.
    "$VENV/bin/python" -m playwright install chromium >/dev/null 2>&1 || echo "playwright browser install failed, trying with the installed browser"
    "$VENV/bin/python" -m behave features \
      --tags='@ui' --tags='~@manual' --tags='~@wip' \
      --no-skipped -f json.pretty -o reports/ui.json -f progress
    ;;
  load)
    # Q102: 5 requests per second for 10 minutes. LOAD_DURATION=60s gives a short run.
    "$VENV/bin/python" -m locust -f load/locustfile.py --headless \
      --host "${API_URL:-http://localhost:8486}" \
      -u 5 -r 5 -t "${LOAD_DURATION:-10m}" --only-summary
    # reports/load.json is written by the locustfile when the run ends
    [ -f reports/load.json ] || echo '{"error": "the load run wrote no report"}' > reports/load.json
    ;;
  *)
    echo "unknown mode '$MODE' (use api, store-down, load or ui)"
    ;;
esac
exit 0
