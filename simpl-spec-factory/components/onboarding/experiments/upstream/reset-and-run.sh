#!/usr/bin/env bash
# Clean upstream stack, test realm, then one API run of the suite. Usage: ./reset-and-run.sh direct|gateway
# Writes api-<mode>.json, run-<mode>.log and classes-<mode>.md here. About 15 minutes.
set -eu
cd "$(dirname "$0")"
MODE=$1
IAA=${IAA:-$HOME/src/wt-requirements/simpl-demo/real-stack/iaa}
docker compose -p simpl-iaa --project-directory "$IAA" -f "$IAA/docker-compose.yml" down -v >/dev/null 2>&1
PWD=$(pwd) docker compose -p simpl-iaa --project-directory "$IAA" -f "$IAA/docker-compose.yml" -f compose.override.yml up -d >/dev/null 2>&1
bash "$IAA/smoke.sh" | tail -1
python3 setup-realm.py
. ./upstream.env
[ "$MODE" = gateway ] && . ./gateway.env
(cd suite && ./run.sh api > "../run-$MODE.log" 2>&1; cp reports/api.json "../api-$MODE.json")
tail -4 "run-$MODE.log"
python3 classify.py "api-$MODE.json" "classes-$MODE.md"
