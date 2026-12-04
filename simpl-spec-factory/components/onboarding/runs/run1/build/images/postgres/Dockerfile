# PostgreSQL 16 (decision E3) with current Alpine packages. The server runs as the postgres user from the start,
# so the gosu helper (an old Go build that only drops root privileges) is not needed and is removed.
FROM postgres:16-alpine@sha256:f2f98726820d0342055351c6e9d36e705f5bfffb3dd53ff556325114b08afb6d
RUN apk upgrade --no-cache && rm -f /usr/local/bin/gosu
USER postgres
