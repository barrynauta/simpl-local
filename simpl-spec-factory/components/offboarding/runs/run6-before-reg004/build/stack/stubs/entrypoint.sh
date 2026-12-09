#!/bin/sh
# Seeds /home/wiremock/mappings from the read-only seed volume (SEED_DIR), then starts WireMock.
set -e
mkdir -p /home/wiremock/mappings /home/wiremock/__files
if [ -n "${SEED_DIR:-}" ] && [ -d "$SEED_DIR/mappings" ]; then cp -r "$SEED_DIR"/mappings/. /home/wiremock/mappings/; fi
exec /docker-entrypoint.sh --port 8080 --global-response-templating --disable-banner \
  --max-request-journal-entries 50000 --extensions stub.StatefulIdpTransformer
