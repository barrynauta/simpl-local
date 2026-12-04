# PostgreSQL 16 with current Alpine packages. gosu is removed (its Go runtime carries HIGH findings); the container
# runs as the postgres user directly, so the entrypoint never needs it.
FROM postgres:16-alpine@sha256:f2f98726820d0342055351c6e9d36e705f5bfffb3dd53ff556325114b08afb6d
RUN apk upgrade --no-cache && rm -f /usr/local/bin/gosu
USER postgres
