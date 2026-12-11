#!/bin/bash
# Builds the Off-boarding run 7 images for the full stack from the run 7 source (read only use of that folder), next to the run 5 images.
# Result: simpl-full-offboarding-be:run7 and simpl-full-offboarding-ui:run7, source checksums in state/offboarding-build-run7.txt.
set -euo pipefail
SRC=${RUN7_SRC:-/Users/barrynauta/src/spec-factory-runs/simpl-open-offboarding-run7/build/work}
HERE=$(cd "$(dirname "$0")/../.." && pwd)
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/be" "$T/fe" "$HERE/state"
cp "$SRC/offboarding-be/Dockerfile" "$SRC/offboarding-be/pom.xml" "$T/be/"; cp -R "$SRC/offboarding-be/src" "$SRC/offboarding-be/openapi" "$T/be/"
rm -rf "$T/be/src/test"
(cd "$SRC/offboarding-fe" && tar cf - --exclude node_modules --exclude coverage --exclude dist --exclude .angular .) | (cd "$T/fe" && tar xf -)
sum() { (cd "$1" && find . -type f | LC_ALL=C sort | xargs shasum -a 256 | shasum -a 256 | cut -d' ' -f1); }
{
  echo "source: $SRC"
  echo "backend context sha256: $(sum "$T/be")"
  echo "ui context sha256: $(sum "$T/fe")"
  echo "built: $(date -u +%FT%TZ)"
} > "$HERE/state/offboarding-build-run7.txt"
docker build -q -t simpl-full-offboarding-be:run7 "$T/be"
docker build -q -t simpl-full-offboarding-ui:run7 "$T/fe"
docker image inspect simpl-full-offboarding-be:run7 simpl-full-offboarding-ui:run7 --format '{{index .RepoTags 0}} {{.Id}} {{.Architecture}}' | tee -a "$HERE/state/offboarding-build-run7.txt"
