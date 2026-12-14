#!/usr/bin/env bash
# One API run of the run 6 suite copy. Usage: ./run-suite.sh upstream|build
#   upstream: simpl-iaa stack (onboarding-be 3.0.4) behind its Tier 1 gateway, with upstream.env and the
#             adapter (set-up and clean-up only). Needs setup-realm.py once after a stack reset, and the
#             WireMock container upstream-run6-stubs (see REPORT.md, Set-up).
#   build:    the run 6 build stack ob-factory-run6 with the suite's own defaults (no adapter).
# Writes api-<target>.json, run-<target>.log and classes-<target>.md here.
set -u
cd "$(dirname "$0")"
T=$1
if [ "$T" = upstream ]; then
  . ./upstream.env
  # Our own WireMock on the simpl-iaa network, alias 'stubs' (same image as the build's stub server).
  docker inspect upstream-run6-stubs >/dev/null 2>&1 || docker run -d --name upstream-run6-stubs \
    --network simpl-iaa_iaa --network-alias stubs -p 51190:8080 ob-factory-run6-wiremock:dev \
    --global-response-templating --disable-banner --port 8080 >/dev/null
  until curl -sf 'http://localhost:51190/__admin/mappings?limit=1' >/dev/null; do sleep 1; done
fi
(cd suite && rm -rf .state && ./run.sh api > "../run-$T.log" 2>&1; cp reports/api.json "../api-$T.json")
tail -5 "run-$T.log"
