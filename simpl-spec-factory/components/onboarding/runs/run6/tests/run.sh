#!/usr/bin/env bash
# Runs the Onboarding API suite. Modes:
#   api         every API scenario through the gateway (not @ui, @wip, @manual, @store_down)
#   store-down  the @store_down scenarios against the second backend (the stack must run it: stack.sh store-down-up)
#   ui          every @ui scenario in a browser (Playwright, Chromium; not @manual, not @wip); fresh browser contexts
#   load        no load test: every Q decision with targets is dropped; writes a report that says so
# Writes reports/<mode>.json (behave JSON) and exits 0 when the run itself worked, whatever the results.
# Configuration comes only from environment variables (see README.md); defaults follow the build profile.
set -u
MODE="${1:-api}"
HERE="$(cd "$(dirname "$0")" && pwd)"
cd "$HERE"
mkdir -p reports .state
REPORT="reports/${MODE}.json"

if [ "$MODE" = "load" ]; then
  cat > "$REPORT" <<'JSON'
{"mode": "load", "status": "not_applicable",
 "reason": "No load test: all Q decisions (Q1 to Q8) are dropped, so no decision gives load or latency targets. See COVERAGE.md."}
JSON
  echo "load: no load targets decided; wrote $REPORT"
  exit 0
fi

PYTHON="${PYTHON:-python3}"
VENV="$HERE/.venv"
if [ ! -x "$VENV/bin/behave" ]; then
  "$PYTHON" -m venv "$VENV" || { echo "cannot create the virtualenv"; exit 2; }
  "$VENV/bin/pip" install --quiet --upgrade pip >/dev/null 2>&1
  "$VENV/bin/pip" install --quiet -r requirements.txt || { echo "cannot install requirements"; exit 2; }
fi
if [ "$MODE" = "ui" ]; then
  if ! "$VENV/bin/python" -c "import playwright, axe_playwright_python" 2>/dev/null; then
    "$VENV/bin/pip" install --quiet -r requirements.txt || { echo "cannot install requirements"; exit 2; }
  fi
  "$VENV/bin/python" -m playwright install chromium >/dev/null 2>&1 || { echo "cannot install Chromium for Playwright"; exit 2; }
  # Every run starts without stored browser sessions: no profile, storage state or old screenshots are reused.
  rm -rf reports/ui-screens
  export RUN_UI_STEPS=1
fi

case "$MODE" in
  api)        TAGS=(--tags=-ui --tags=-wip --tags=-manual --tags=-store_down) ;;
  store-down) TAGS=(--tags=store_down --tags=-wip) ;;
  ui)         TAGS=(--tags=ui --tags=-wip --tags=-manual --tags=-store_down) ;;
  *) echo "unknown mode '$MODE' (api, store-down, ui, load)"; exit 2 ;;
esac

rm -f "$REPORT"
"$VENV/bin/behave" features "${TAGS[@]}" --no-capture \
  --format=json --outfile="$REPORT" --format=progress "${@:2}"
RC=$?

if "$VENV/bin/python" -c "import json,sys; json.load(open(sys.argv[1]))" "$REPORT" 2>/dev/null; then
  echo "behave exit code $RC; report in $REPORT"
  exit 0
fi
echo "the run did not produce a readable report (behave exit code $RC)"
exit 2
