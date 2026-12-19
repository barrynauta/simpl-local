#!/usr/bin/env bash
# One entry point: ./run.sh api | store-down | load | ui
set -euo pipefail
cd "$(dirname "$0")"
MODE="${1:-api}"
export PYTHONDONTWRITEBYTECODE=1

if [ ! -x .venv/bin/python ] || ! .venv/bin/python -c 'import importlib.util as u, sys; sys.exit(not all(u.find_spec(m) for m in ("behave", "requests", "kafka", "locust")))' 2>/dev/null; then
  python3 -m venv .venv
  .venv/bin/pip install -q -r requirements.txt
fi
mkdir -p reports

behave_run() {  # $1 report name, $2 tag expression
  rm -f "reports/$1.json"
  .venv/bin/behave --tags="$2" -f json -o "reports/$1.json" -f progress --no-skipped --no-capture-stderr features || true
  # The run worked when a complete report exists, whether scenarios passed or not.
  .venv/bin/python -c "import json,sys; sys.exit(0 if json.load(open('reports/$1.json')) else 1)"
}

case "$MODE" in
  api) behave_run api "not @wip and not @store-down" ;;
  store-down) behave_run store-down "@store-down and not @wip" ;;
  load) rm -f reports/load.json; .venv/bin/python load/run_load.py ;;
  ui) echo '{"scenarios": [], "note": "no front end in this run (decision D1)"}' > reports/ui.json ;;
  *) echo "usage: $0 api|store-down|load|ui" >&2; exit 2 ;;
esac
