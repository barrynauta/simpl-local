#!/usr/bin/env bash
# Entry point of the suite. ./run.sh api | ui | store-down | load. Exits 0 when the run itself worked.
cd "$(dirname "$0")" || exit 1
MODE="${1:-api}"
shift || true
mkdir -p reports
if [ ! -d .venv ]; then
  python3 -m venv .venv && .venv/bin/pip install -q -r requirements.txt || { echo "virtualenv setup failed" >&2; exit 2; }
fi
PY=.venv/bin/python
case "$MODE" in
  api)
    # default API scenarios: not @wip, not @ui, not @store-down
    $PY -m behave features --no-skipped --tags='~@wip' --tags='~@ui' --tags='~@store-down' \
      -f json.pretty -o reports/api.json -f progress "$@"
    ;;
  ui)
    # browser scenarios (@ui, with the @a11y axe checks); every run opens new browser contexts, no stored sessions
    $PY -c "import playwright" 2>/dev/null || { .venv/bin/pip install -q -r requirements.txt || exit 2; }
    $PY -m playwright install chromium >/dev/null 2>&1
    $PY -m behave features --no-skipped --tags='@ui' --tags='~@wip' --tags='~@manual' \
      -f json.pretty -o reports/ui.json -f progress "$@"
    ;;
  store-down)
    $PY -m behave features --no-skipped --tags='@store-down' --tags='~@wip' \
      -f json.pretty -o reports/store-down.json -f progress "$@"
    ;;
  load)
    $PY load/run_load.py "$@"
    ;;
  dry-run)
    $PY -m behave features --dry-run --no-summary -f progress "$@"
    ;;
  *)
    echo "usage: ./run.sh api|ui|store-down|load|dry-run" >&2; exit 2;;
esac
exit 0
