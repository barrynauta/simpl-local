# Pinned upstream PostgreSQL with the Alpine packages upgraded. The container runs as the postgres user,
# so the entrypoint never needs gosu, which carries the Go standard library findings (SECURITY-SCAN.md).
FROM postgres:16-alpine@sha256:38fc304aa5b136f221507ef048367b45c83eb46f171b72bb944de128966a79d6
RUN apk upgrade --no-cache && rm -f /usr/local/bin/gosu
USER postgres
