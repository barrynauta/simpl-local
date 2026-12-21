# syntax=docker/dockerfile:1.7
# Builds one service of the reactor (MODULE = contract-manager or contract-ui).
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
ARG MODULE
WORKDIR /src
COPY pom.xml ./
COPY common/pom.xml common/
COPY contract-manager/pom.xml contract-manager/
COPY contract-ui/pom.xml contract-ui/
COPY common/src common/src
COPY contract-manager/src/main contract-manager/src/main
COPY contract-ui/src/main contract-ui/src/main
RUN --mount=type=cache,target=/root/.m2 \
    mvn -q -B -pl ${MODULE} -am package -DskipTests -Dspotless.check.skip=true -Djacoco.skip=true \
    && cp ${MODULE}/target/${MODULE}.jar /app.jar

FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN apk upgrade --no-cache && addgroup -S app && adduser -S app -G app
COPY --from=build /app.jar /app/app.jar
USER app
# A short DNS cache so that a replaced store or broker container is found again within seconds
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError -Dsun.net.inetaddr.ttl=5"
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
