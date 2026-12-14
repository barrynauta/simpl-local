#!/bin/bash
# The whole migration test, repeatable. Upstream must already be stopped (swap on) and results/migration-upstream-before.json taken
# from upstream (dump_api.py on 52101 while upstream ran). Steps: fresh auth_onboarding_mig, the delivered build runs its Flyway there,
# stop it, migrate.py, start it, dump through the build's API, compare, then use the data through the gateway.
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd); RES=$HERE/../results
FULL=${FULL:-/Users/barrynauta/wt-offb/simpl-demo/real-stack/full}
PSQL="docker exec simpl-full-postgres-1 psql -U postgres -At"
docker stop simpl-full-onboarding-be-1 >/dev/null 2>&1 || true
$PSQL -c "DROP DATABASE IF EXISTS auth_onboarding_mig" -c "CREATE DATABASE auth_onboarding_mig OWNER auth_onboarding"
(cd "$FULL" && SWAP_DB=auth_onboarding_mig ./swap/swap.sh on) | tail -1        # delivered build (round 1 image), Flyway V1
docker stop simpl-full-onboarding-be-1 >/dev/null
python3 "$HERE/migrate.py" | tee "$RES/migration-run.out"
docker start simpl-full-onboarding-be-1 >/dev/null
for _ in $(seq 1 40); do [ "$(docker inspect -f '{{.State.Health.Status}}' simpl-full-onboarding-be-1)" = healthy ] && break; sleep 3; done
. "$HERE/tokens.sh"
python3 "$HERE/dump_api.py" http://localhost:52101 "$RES/migration-build-after.json"
python3 "$HERE/compare_api.py" "$RES/migration-upstream-before.json" "$RES/migration-build-after.json" "$RES/migration-compare.md" >/dev/null
sed -n 1,25p "$RES/migration-compare.md"
bash "$HERE/after-migration-checks.sh" | tee "$RES/migration-after-checks.out"
