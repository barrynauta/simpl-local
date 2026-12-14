#!/usr/bin/env bash
# One entry point: ./run.sh api | store-down | ui | load
# Exits 0 when the run itself worked, whether scenarios pass or fail.
set -u
cd "$(dirname "$0")" || exit 1
mode="${1:-api}"
mkdir -p reports

prepare() {  # $1 requirements file
  [ -x .venv/bin/python ] || python3 -m venv .venv || exit 1
  local marker=".venv/.installed-$1"
  if [ ! -f "$marker" ] || [ "$1" -nt "$marker" ]; then
    .venv/bin/pip install -q -r "$1" || exit 1
    touch "$marker"
  fi
}

run_behave() {  # $1 tag expression, $2 report name
  rm -f "reports/$2.json"
  .venv/bin/behave --tags="$1" -f json.pretty -o "reports/$2.json" -f progress3 --no-capture-stderr
  .venv/bin/python - "reports/$2.json" <<'PY'
import json, sys
features = json.load(open(sys.argv[1]))
ran = [s for f in features for s in f.get("elements", [])
       if s.get("type") != "background" and s.get("status") in ("passed", "failed", "error")]
print("scenarios run: %d, passed: %d" % (len(ran), sum(s["status"] == "passed" for s in ran)))
sys.exit(0 if ran else 1)
PY
}

case "$mode" in
  api)
    prepare requirements.txt
    run_behave "not @ui and not @store-down and not @wip" api
    ;;
  store-down)
    prepare requirements.txt
    run_behave "@store-down and not @wip" store-down
    ;;
  ui)
    prepare requirements.txt
    prepare requirements-ui.txt
    .venv/bin/python -m playwright install chromium >/dev/null || exit 1
    rm -rf reports/ui-failures
    # each login uses a new browser context: no stored sessions
    run_behave "@ui and not @wip and not @manual" ui
    ;;
  load)
    prepare requirements.txt
    prepare requirements-load.txt
    export LOAD_DURATION="${LOAD_DURATION:-600s}"
    rm -f reports/load.json
    # the load mappings are removed however the run ends
    trap '.venv/bin/python load/setup.py remove' EXIT
    .venv/bin/python load/setup.py || exit 1
    .venv/bin/locust -f load/locustfile.py --headless -u 7 -r 7 -t "$LOAD_DURATION" --only-summary
    [ -s reports/load.json ]
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load" >&2
    exit 2
    ;;
esac
