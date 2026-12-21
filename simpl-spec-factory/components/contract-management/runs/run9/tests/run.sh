#!/usr/bin/env bash
# Entry point: ./run.sh api | ui | store-down | load. Exit 0 when the run itself worked.
set -euo pipefail
cd "$(dirname "$0")"
mode="${1:-api}"
# No front end in this run (decision D1): no browser, no venv and no stack needed.
# The report is behave JSON with one skipped feature and no scenarios.
if [ "$mode" = ui ]; then
  mkdir -p reports
  printf '%s\n' '[{"keyword": "Feature", "name": "no front end in this run (decision D1)", "location": "run.sh:1", "tags": [], "status": "skipped", "elements": []}]' > reports/ui.json
  echo "no front end in this run (decision D1)"
  exit 0
fi
if [ ! -x .venv/bin/python ] || ! { .venv/bin/python -c "import behave, requests, kafka" && .venv/bin/locust --version; } >/dev/null 2>&1; then
  "${PYTHON:-python3}" -m venv .venv
  .venv/bin/pip install -q --upgrade pip
  .venv/bin/pip install -q -r requirements.txt
fi
mkdir -p reports
rm -f "reports/$mode.json"
case "$mode" in
  api)        tags="not @wip and not @ui and not @store-down" ;;
  store-down) tags="@store-down and not @wip" ;;
  load)
    .venv/bin/locust -f load/locustfile.py --headless --only-summary \
      -u "${LOAD_USERS:-50}" -r "${LOAD_SPAWN_RATE:-10}" -t "${LOAD_DURATION:-10m}" --exit-code-on-error 0
    test -s reports/load.json
    exit 0 ;;
  *) echo "usage: ./run.sh api|ui|store-down|load" >&2; exit 2 ;;
esac
.venv/bin/behave --tags="$tags" -f json.pretty -o "reports/$mode.json" -f progress --no-capture-stderr || true
test -s "reports/$mode.json"
