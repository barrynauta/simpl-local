# PostgreSQL 16 with the security updates of Alpine, and without gosu: the server starts as the user postgres.
FROM postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93
RUN apk upgrade --no-cache && rm /usr/local/bin/gosu
USER postgres
