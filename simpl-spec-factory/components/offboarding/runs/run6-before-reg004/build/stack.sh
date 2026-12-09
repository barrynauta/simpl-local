#!/usr/bin/env bash
# Test stack of the Offboarding build. Usage: bash stack.sh up | down | images | store-down-up | store-down-down
set -euo pipefail
cd "$(dirname "$0")"
P=offb-factory-run6
dc() { docker compose -p "$P" "$@"; }
case "${1:-}" in
  up)
    if [ ! -f offboarding-be/target/offboarding-be.jar ]; then
      (cd offboarding-be && MAVEN_OPTS="-Daether.enhancedLocalRepository.trackingFilename=_none_" ./mvnw -q -DskipTests package)
    fi
    dc up -d --build --wait ;;
  down)
    dc --profile store-down down -v --remove-orphans ;;
  images)
    { dc --profile store-down config --images
      # base images of the Dockerfiles in stack/ (the build stage is not part of a final image, listed for the scan)
      echo "alpine:3.22@sha256:49340b346798875b5592e5d420241f2f9cfba5f47e62ebb1446a1b34734e898f"
      echo "wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3"
      echo "maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320"; } | sort -u ;;
  store-down-up)
    dc --profile store-down up -d --no-deps --wait backend-store-down ;;
  store-down-down)
    dc --profile store-down rm -sf backend-store-down ;;
  *)
    echo "usage: bash stack.sh up|down|images|store-down-up|store-down-down" >&2; exit 2 ;;
esac
