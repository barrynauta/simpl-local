# WireMock with the stub-state extension of the Identity Provider stub (E113, E116, E124).
FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3 AS wiremock
FROM eclipse-temurin:21-jdk-alpine@sha256:c07bb82e004a166b5d3d63b84ad70e2e822f228505e2e0c0b8dfdc2890d22f13 AS build
COPY --from=wiremock /var/wiremock/lib/wiremock-standalone.jar /lib/wiremock.jar
COPY extension/StubState.java /src/eu/europa/ec/simpl/offboarding/stubs/StubState.java
RUN mkdir /classes && javac --release 17 -d /classes -cp /lib/wiremock.jar /src/eu/europa/ec/simpl/offboarding/stubs/StubState.java \
    && jar cf /stub-state.jar -C /classes .
FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/* /usr/bin/pebble
COPY --from=build /stub-state.jar /var/wiremock/extensions/stub-state.jar
