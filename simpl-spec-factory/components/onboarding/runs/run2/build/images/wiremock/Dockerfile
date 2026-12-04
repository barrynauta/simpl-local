# WireMock (dependency stubs) with current Ubuntu packages. pebble, an unused service manager binary with HIGH
# findings in its Go runtime, is removed. Runs as an unprivileged user.
FROM wiremock/wiremock:3.13.2-3@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get -y upgrade && apt-get clean \
 && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
 && useradd --system --uid 10002 --home-dir /home/wiremock --shell /usr/sbin/nologin wiremock \
 && chown -R 10002:10002 /home/wiremock /var/wiremock 2>/dev/null || chown -R 10002:10002 /home/wiremock
USER 10002
