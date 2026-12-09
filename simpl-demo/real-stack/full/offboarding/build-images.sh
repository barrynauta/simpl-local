#!/bin/bash
# Phase 5: builds the Off-boarding backend and UI images from the source of the factory run 5 (read only use of that folder).
# WARNING (8 Dec 2026): the image tags offb-factory-run5-backend:local and offb-factory-run5-ui:local were replaced by a later local-model run, so they are NOT used.
# The Dockerfiles of run 5 are used unchanged; only the files they COPY are copied to a temporary directory first (the UI folder holds a large node_modules),
# so nothing in the run folder is touched. Result: simpl-full-offboarding-be:run5 and simpl-full-offboarding-ui:run5, checksums in state/offboarding-build.txt.
set -euo pipefail
SRC=${RUN5_SRC:-/Users/barrynauta/src/spec-factory-runs/simpl-open-offboarding-run5/build/work}
HERE=$(cd "$(dirname "$0")/.." && pwd)
T=$(mktemp -d); trap 'rm -rf "$T"' EXIT
mkdir -p "$T/backend/src" "$T/ui" "$HERE/state"
cp "$SRC/backend/Dockerfile" "$SRC/backend/pom.xml" "$T/backend/"; cp -R "$SRC/backend/src/main" "$T/backend/src/main"
cp "$SRC/ui/Dockerfile" "$SRC/ui/nginx.conf" "$SRC/ui/package.json" "$SRC/ui/package-lock.json" "$SRC/ui/index.html" "$SRC/ui/vite.config.ts" "$SRC/ui/tsconfig.json" "$T/ui/"
cp -R "$SRC/ui/public" "$SRC/ui/src" "$SRC/ui/docker" "$T/ui/"
sum() { (cd "$1" && find . -type f | LC_ALL=C sort | xargs shasum -a 256 | shasum -a 256 | cut -d' ' -f1); }
{
  echo "source: $SRC"
  echo "git: $(git -C "$SRC" rev-parse --show-toplevel 2>/dev/null) HEAD $(git -C "$SRC" rev-parse --short HEAD 2>/dev/null); the build folder is untracked there (git status: ?? build/work), so the checksums below identify the source"
  echo "backend context sha256 (all files that the Dockerfile copies): $(sum "$T/backend")"
  echo "ui context sha256: $(sum "$T/ui")"
  echo "backend/pom.xml sha256: $(shasum -a 256 "$T/backend/pom.xml" | cut -d' ' -f1)"
  echo "ui/package-lock.json sha256: $(shasum -a 256 "$T/ui/package-lock.json" | cut -d' ' -f1)"
  echo "built: $(date -u +%FT%TZ)"
} > "$HERE/state/offboarding-build.txt"
docker build -t simpl-full-offboarding-be:run5 "$T/backend"
docker build -t simpl-full-offboarding-ui:run5 "$T/ui"
docker image inspect simpl-full-offboarding-be:run5 simpl-full-offboarding-ui:run5 --format '{{index .RepoTags 0}} {{.Id}} {{.Architecture}}' | tee -a "$HERE/state/offboarding-build.txt"
