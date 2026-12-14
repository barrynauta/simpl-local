#!/usr/bin/env bash
# One entry point: ./run.sh api | ui | store-down | load
# Writes reports/<mode>.json. Exits 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")"
MODE="${1:-api}"

setup_venv() {  # $1 = venv directory, $2 = requirements file
  # a venv copied from another directory still loads its packages from there: build it again
  if [ -f "$1/pyvenv.cfg" ] && ! grep -qF "$PWD/$1" "$1/pyvenv.cfg"; then
    rm -rf "${1:?}"
  fi
  if [ ! -f "$1/.ready-$2" ]; then
    python3 -m venv "$1" || exit 1
    "$1/bin/pip" install -q -r "$2" || exit 1
    touch "$1/.ready-$2"
  fi
}

run_behave() {  # $1 = report name, $2 = tag expression, $3 = venv, $4 = requirements
  local venv="${3:-.venv}"
  setup_venv "$venv" "${4:-requirements.txt}"
  mkdir -p reports
  rm -f "reports/$1.json"
  "$venv/bin/behave" --tags="$2" -f json -o "reports/$1.json" -f progress
  # behave exits 1 when scenarios fail; the run worked when it wrote a report that parses
  "$venv/bin/python" -c 'import json,sys; sys.exit(0 if json.load(open(sys.argv[1])) else 1)' "reports/$1.json"
}

case "$MODE" in
  api)
    run_behave api "not @wip and not @ui and not @store-down"
    ;;
  ui)
    setup_venv .venv-ui requirements-ui.txt
    .venv-ui/bin/playwright install chromium >/dev/null || exit 1
    rm -rf reports/screenshots
    run_behave ui "@ui and not @wip and not @manual" .venv-ui requirements-ui.txt
    ;;
  store-down)
    run_behave store-down "@store-down and not @wip and not @ui"
    ;;
  load)
    setup_venv .venv-load requirements-load.txt
    mkdir -p reports
    rm -f reports/load.json
    .venv-load/bin/locust -f load/locustfile.py --headless -u 5 -r 5 \
      -t "${LOAD_DURATION:-10m}" --stop-timeout 70 --only-summary
    test -s reports/load.json
    ;;
  *)
    echo "usage: $0 api|ui|store-down|load" >&2
    exit 2
    ;;
esac
