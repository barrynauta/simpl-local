FROM postgres:16-alpine@sha256:f2f98726820d0342055351c6e9d36e705f5bfffb3dd53ff556325114b08afb6d
# OS upgrade; the server runs as postgres from the start, so gosu (Go, Trivy findings in its stdlib) is not needed
RUN apk upgrade --no-cache && rm -f /usr/local/bin/gosu
USER postgres
