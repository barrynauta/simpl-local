#!/usr/bin/env bash
# Runs the black-box suite of offboarding-be.
#   ./run.sh api         every API scenario except @ui, @wip and @store_down   -> reports/api.json
#   ./run.sh store-down  the @store_down scenarios against STORE_DOWN_API_URL  -> reports/store-down.json
#   ./run.sh load        the Locust load test of Q101 and Q102                 -> reports/load.json
#   ./run.sh ui          the browser scenarios (@ui, @a11y) against UI_URL     -> reports/ui.json
#                        (Playwright, Chromium; every scenario starts in a new browser context, no stored session)
# Each mode makes its own virtual environment on first use. The script exits 0 whenever the run itself
# worked, whether scenarios passed or failed; it exits non-zero only when the run could not happen.
set -uo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
cd "$HERE"
MODE="${1:-api}"
shift || true
mkdir -p reports

venv() {
  local dir="$1" req="$2"
  if [ ! -x "$dir/bin/python" ]; then
    python3 -m venv "$dir" || return 1
    "$dir/bin/pip" install --quiet --upgrade pip >/dev/null 2>&1
    "$dir/bin/pip" install --quiet -r "$req" || return 1
  fi
}

run_behave() {
  local report="$1"; shift
  local env_dir="${BEHAVE_VENV:-.venv}" req="${BEHAVE_REQ:-requirements.txt}"
  venv "$env_dir" "$req" || { echo "could not set up $env_dir" >&2; exit 2; }
  PYTHONPATH="$HERE/lib" "$env_dir/bin/behave" --no-capture --format=json.pretty --outfile="$report" \
    --format=progress "$@"
  local rc=$?
  # behave exits 1 when a scenario fails; anything else means the run itself broke
  if [ "$rc" -gt 1 ] || [ ! -s "$report" ]; then
    echo "behave did not complete (exit $rc)" >&2
    exit 2
  fi
  exit 0
}

case "$MODE" in
  api)
    run_behave reports/api.json --tags='not @ui' --tags='not @wip' --tags='not @store_down' "$@"
    ;;
  ui)
    : "${UI_URL:=http://localhost:4733}"
    export UI_URL
    venv .venv-ui requirements-ui.txt || { echo "could not set up .venv-ui" >&2; exit 2; }
    .venv-ui/bin/python -m playwright install chromium >/dev/null 2>&1 || { echo "could not install Chromium for Playwright" >&2; exit 2; }
    rm -rf reports/ui-screenshots
    BEHAVE_VENV=.venv-ui BEHAVE_REQ=requirements-ui.txt \
      run_behave reports/ui.json --tags='@ui' --tags='not @manual' --tags='not @wip' "$@"
    ;;
  store-down)
    : "${STORE_DOWN_API_URL:=http://localhost:8489}"
    export STORE_DOWN_API_URL
    run_behave reports/store-down.json --tags='@store_down' --tags='not @wip' "$@"
    ;;
  load)
    venv .venv-load requirements-load.txt || { echo "could not set up .venv-load" >&2; exit 2; }
    venv .venv requirements.txt >/dev/null 2>&1 || true
    "$HERE/.venv-load/bin/pip" install --quiet -r requirements.txt >/dev/null 2>&1 || true
    USERS="${LOAD_USERS:-5}"
    DURATION="${LOAD_DURATION:-10m}"
    PYTHONPATH="$HERE/lib" LOAD_REPORT="$HERE/reports/load.json" .venv-load/bin/locust -f load/locustfile.py \
      --headless --users "$USERS" --spawn-rate "$USERS" --run-time "$DURATION" --only-summary \
      --host "${API_URL:-http://localhost:8486}" "$@"
    if [ ! -s reports/load.json ]; then
      echo "locust did not write reports/load.json" >&2
      exit 2
    fi
    exit 0
    ;;
  *)
    echo "usage: $0 api|store-down|load|ui" >&2
    exit 64
    ;;
esac
