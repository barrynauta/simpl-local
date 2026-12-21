# syntax=docker/dockerfile:1
# One build stage for both services (shared 'common' module), one runtime target per service.
FROM maven:3.9-eclipse-temurin-21-alpine@sha256:308cba8b638ed7e4658cea3f8399066219466211c805f6d5728c3c9c7614661b AS build
WORKDIR /src
COPY pom.xml .
COPY common/pom.xml common/
COPY contract-manager/pom.xml contract-manager/
COPY contract-ui/pom.xml contract-ui/
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline -DskipTests || true
COPY common/src common/src
COPY contract-manager/src/main contract-manager/src/main
COPY contract-ui/src/main contract-ui/src/main
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests -Djacoco.skip=true

FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70 AS runtime
# gpg is not needed at runtime; removing it also removes sqlite-libs (SECURITY-SCAN.md).
RUN apk upgrade --no-cache \
 && apk del --no-cache $(apk info | grep -E '^(gnupg|gpg|pinentry)') \
 && addgroup -S app && adduser -S app -G app
WORKDIR /app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"

FROM runtime AS contract-manager
COPY --from=build /src/contract-manager/target/contract-manager.jar /app/app.jar
USER app
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

FROM runtime AS contract-ui
COPY --from=build /src/contract-ui/target/contract-ui.jar /app/app.jar
USER app
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
