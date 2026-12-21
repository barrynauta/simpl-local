#!/usr/bin/env bash
# One entry point. Exits 0 when the run itself worked, whether scenarios pass or fail.
set -euo pipefail
cd "$(dirname "$0")"
MODE="${1:-api}"
mkdir -p reports

if [ "$MODE" = "ui" ]; then
  echo '{"note": "no front end in this run (decision D1)", "features": []}' > reports/ui.json
  exit 0
fi

if [ ! -x .venv/bin/python ] || [ ! -f .venv/.ok ]; then
  python3 -m venv .venv
  .venv/bin/pip install -q --upgrade pip
  .venv/bin/pip install -q -r requirements.txt
  touch .venv/.ok
fi

behave_run() { # $1 report name, rest: behave arguments
  local name="$1"; shift
  rm -f "reports/$name.json"
  set +e
  .venv/bin/python -m behave --no-capture-stderr -f json.pretty -o "reports/$name.json" -f progress "$@" features
  local rc=$?
  set -e
  # rc 1 means failed scenarios; the run worked when a report was written
  if [ -s "reports/$name.json" ] && [ "$rc" -le 1 ]; then return 0; fi
  return 1
}

case "$MODE" in
  api) behave_run api --tags="not @wip and not @store-down and not @ui" ;;
  store-down) behave_run store-down --tags="@store-down and not @wip" ;;
  load)
    rm -f reports/load.json
    .venv/bin/python load/run_load.py
    test -s reports/load.json ;;
  *) echo "usage: run.sh api|store-down|load|ui" >&2; exit 2 ;;
esac
