# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-alpine-3.24@sha256:82801f9dcdcbad5a05082aba8c86d1da5b72ccb498e71318b1f91b5a477887b3 AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY common common
COPY contract-manager/pom.xml contract-manager/pom.xml
COPY contract-ui/pom.xml contract-ui/pom.xml
COPY contract-manager/src contract-manager/src
RUN --mount=type=cache,target=/root/.m2 ./mvnw -q -B -pl contract-manager -DskipTests -Dspotless.check.skip=true -Djacoco.skip=true package

FROM eclipse-temurin:21-jre-alpine-3.24@sha256:ac05c3c42b7c2f1a52c9bd52f01041fa1958231b15ebeae7420429cbc5baf474
# gnupg (and with it sqlite-libs) is only needed to verify downloads at build time of the base image.
RUN apk upgrade --no-cache && apk del --no-cache gnupg && adduser -D -u 10001 app
WORKDIR /app
COPY --from=build /src/contract-manager/target/contract-manager.jar app.jar
USER 10001
EXPOSE 8085
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=5s --timeout=3s --start-period=60s --retries=30 CMD wget -qO- http://127.0.0.1:8085/health | grep -q '"UP"' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
