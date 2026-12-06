#!/usr/bin/env bash
# Runs the Off-boarding test suite against a running stack.
#   ./run.sh api         the API scenarios, writes reports/api.json
#   ./run.sh store-down  the scenarios that need the backend with an unreachable store, writes reports/store-down.json
#   ./run.sh ui          the browser scenarios (@ui, @a11y), writes reports/ui.json (needs Playwright with Chromium)
#   ./run.sh load        the Locust load test, writes reports/load.json (LOAD_DURATION, default 10m)
# Every setting comes from an environment variable (see README.md). Extra arguments go to behave.
# Exit code 0 when the run itself worked, also when scenarios failed (the verdict is in the report).
set -u
HERE="$(cd "$(dirname "$0")" && pwd)"
cd "$HERE" || exit 2
MODE="${1:-api}"
[ $# -gt 0 ] && shift
mkdir -p reports

PY="${PYTHON:-python3}"
if [ ! -x .venv/bin/python ]; then
  "$PY" -m venv .venv || { echo "run.sh: cannot create the virtualenv" >&2; exit 2; }
fi
if ! .venv/bin/python -c "import behave, requests, jsonschema, yaml, confluent_kafka, locust, playwright, axe_playwright_python" >/dev/null 2>&1; then
  .venv/bin/python -m pip install --quiet --disable-pip-version-check -r requirements.txt \
    || { echo "run.sh: pip install failed" >&2; exit 2; }
fi

run_behave() {
  local name="$1" tags="$2"; shift 2
  local targs=(); local t; for t in $tags; do targs+=("--tags=$t"); done
  rm -f "reports/$name.json"
  .venv/bin/python -m behave --no-capture "${targs[@]}" -f json -o "reports/$name.json" -f progress "$@"
  local rc=$?
  if [ -s "reports/$name.json" ] && .venv/bin/python -c "import json,sys; json.load(open('reports/$name.json'))" 2>/dev/null; then
    .venv/bin/python - "reports/$name.json" <<'PY'
import json, sys
d = json.load(open(sys.argv[1]))
c = {"passed": 0, "failed": 0, "skipped": 0, "undefined": 0}
for f in d:
    for e in f.get("elements", []):
        if e.get("type") != "scenario":
            continue
        s = e.get("status", "skipped")
        c[s] = c.get(s, 0) + 1
print("run.sh: scenarios " + ", ".join("%s %d" % kv for kv in c.items()))
PY
    return 0
  fi
  echo "run.sh: behave ended with $rc and wrote no report" >&2
  return 2
}

case "$MODE" in
  api)
    run_behave api "-@wip -@ui -@store-down" "$@"
    ;;
  store-down)
    run_behave store-down "@store-down -@wip -@ui" "$@"
    ;;
  ui)
    # Every run starts without stored browser sessions: the browser is started fresh and each scenario gets its own empty context.
    rm -rf reports/ui-screenshots
    .venv/bin/python -m playwright install chromium >/dev/null 2>&1 || true
    run_behave ui "@ui -@wip -@manual" "$@"
    ;;
  load)
    DURATION="${LOAD_DURATION:-10m}"
    rm -f reports/load.json
    .venv/bin/python -m locust -f load/locustfile.py --headless --users "${LOAD_USERS:-5}" --spawn-rate "${LOAD_USERS:-5}" \
      --run-time "$DURATION" --only-summary "$@"
    if [ -s reports/load.json ]; then echo "run.sh: wrote reports/load.json"; exit 0; fi
    echo "run.sh: the load test wrote no reports/load.json" >&2
    exit 2
    ;;
  *)
    echo "usage: $0 api|store-down|ui|load [behave or locust arguments]" >&2
    exit 2
    ;;
esac
