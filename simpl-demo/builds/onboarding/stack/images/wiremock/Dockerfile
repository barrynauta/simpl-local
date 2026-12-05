# WireMock stubs (E6) with the Ubuntu security fixes applied. gosu is removed: the entrypoint only uses it when the
# container is started with -e uid=..., which this stack never does, and its old Go runtime carries the CRITICAL
# findings of the base image.
FROM wiremock/wiremock:3.13.2-1@sha256:8bdd64a25db911ba521a38aebf1590d96767c2d29f3e941e2f496a760bbdf47d
RUN apt-get update && apt-get upgrade -y --no-install-recommends && apt-get clean \
    && rm -rf /var/lib/apt/lists/* /usr/local/bin/gosu
