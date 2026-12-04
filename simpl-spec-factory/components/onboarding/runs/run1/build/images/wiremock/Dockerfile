# WireMock 3.13.2 for the dependency stubs (decision E6) with current Ubuntu packages. The pebble service manager of
# the base image is not used by the WireMock entrypoint and is removed.
FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get upgrade -y --no-install-recommends \
    && rm -rf /var/lib/apt/lists/* /usr/bin/pebble
