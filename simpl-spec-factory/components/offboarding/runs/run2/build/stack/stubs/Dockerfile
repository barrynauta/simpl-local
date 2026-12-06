FROM maven:3.9-eclipse-temurin-21-alpine@sha256:308cba8b638ed7e4658cea3f8399066219466211c805f6d5728c3c9c7614661b AS build
WORKDIR /src
COPY extension/pom.xml .
RUN mvn -B -q dependency:go-offline
COPY extension/src src
RUN mvn -B -q -o package

FROM wiremock/wiremock:3.13.2@sha256:0d4ecb3e4dc8213fd7a4d37d6a78f6e6b553a6d2e15bd51b0999781282ac61b3
COPY --from=build /src/target/status-keeper-1.0.0.jar /var/wiremock/extensions/status-keeper.jar
COPY mappings /home/wiremock/mappings/static
RUN apt-get update && apt-get upgrade -y && apt-get clean && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
    && useradd -r -u 10001 wiremock-user && mkdir -p /home/wiremock/mappings/generated && chown -R 10001 /home/wiremock /var/wiremock
USER 10001
