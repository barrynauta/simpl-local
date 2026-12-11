FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /src
COPY extension/pom.xml .
RUN mvn -q dependency:go-offline
COPY extension/src src
RUN mvn -q package

FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
USER root
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/* /usr/bin/pebble
COPY --from=build /src/target/idp-state.jar /var/wiremock/extensions/idp-state.jar
COPY mappings /home/wiremock/mappings/defaults
