# Stateful WireMock for the neighbours of the Offboarding service (Identity Provider, Catalogue, Onboarding, Users and Roles).
FROM maven@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /b
COPY ext/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY ext/src src
RUN mvn -q -B -DskipTests package

FROM wiremock/wiremock@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
USER root
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/* /usr/bin/pebble
COPY --from=build /b/target/idp-state-extension.jar /var/wiremock/extensions/
COPY mappings /home/wiremock/mappings
RUN mkdir -p /home/wiremock/mappings/generated
# Local (per mapping) templating only: no --global-response-templating. The extension post-processes Identity Provider answers.
CMD ["--extensions", "eu.simpl.offb.stubs.IdpStateExtension", "--max-request-journal-entries", "50000", "--container-threads", "60"]
