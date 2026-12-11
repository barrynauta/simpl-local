FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /build
COPY ext/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY ext/src src
RUN mvn -q -B package -DskipTests

FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
# OS fixes and removal of the unused pebble binary (SECURITY-SCAN.md)
RUN apt-get update && apt-get upgrade -y --no-install-recommends && rm -rf /var/lib/apt/lists/* /usr/bin/pebble
COPY --from=build /build/target/stateful-idp-stub.jar /var/wiremock/extensions/stateful-idp-stub.jar
COPY entrypoint.sh /entrypoint-stack.sh
ENTRYPOINT ["/bin/sh", "/entrypoint-stack.sh"]
