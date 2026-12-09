# Store of the onboarding backend: the pinned upstream image with its OS packages patched.
# gosu is only used when the entrypoint starts as root. The container runs as user postgres,
# so gosu (a Go binary with old standard library findings) is removed.
FROM postgres:16-alpine@sha256:a0aa83bb6b608d6d3471e79745b6be0fd25f09d1ae6a2ad87bb4b0074816ffbf
RUN apk upgrade --no-cache && rm -f /usr/local/bin/gosu
USER postgres
