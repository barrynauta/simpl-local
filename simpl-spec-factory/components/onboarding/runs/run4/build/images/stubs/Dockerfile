# Stubs of the dependencies (IdP, SAP, validation, eIDAS user info): pinned WireMock image
# with its OS packages patched. Ubuntu's pebble service manager is not used by WireMock.
FROM wiremock/wiremock:3x@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
RUN apt-get update && apt-get -y upgrade && apt-get clean && rm -rf /var/lib/apt/lists/* /usr/bin/pebble
