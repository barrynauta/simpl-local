FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
COPY mappings /home/wiremock/mappings/static
RUN apt-get update && apt-get upgrade -y && apt-get clean && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
    && useradd -r -u 10001 wiremock-user && mkdir -p /home/wiremock/mappings/generated && chown -R 10001 /home/wiremock /var/wiremock
USER 10001
