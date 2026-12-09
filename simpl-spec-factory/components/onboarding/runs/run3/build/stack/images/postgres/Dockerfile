# PostgreSQL 16 (E3) with the Alpine security fixes applied on top of the pinned base. The container runs as the
# postgres user from the start, so the entrypoint never needs gosu; gosu is removed because its old Go runtime
# carries the remaining HIGH and CRITICAL findings of the base image.
FROM postgres:16-alpine@sha256:f2f98726820d0342055351c6e9d36e705f5bfffb3dd53ff556325114b08afb6d
RUN apk upgrade --no-cache && rm -f /usr/local/bin/gosu
USER postgres
