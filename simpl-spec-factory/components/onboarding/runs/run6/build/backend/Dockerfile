# syntax=docker/dockerfile:1.7
# Onboarding backend. Base images pinned by digest. Runs as a non-root user; no secrets in the image (E7).
FROM maven:3.9-eclipse-temurin-21-alpine@sha256:308cba8b638ed7e4658cea3f8399066219466211c805f6d5728c3c9c7614661b AS build
WORKDIR /src
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -ntp dependency:go-offline -DexcludeReactor=true || true
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -ntp package -DskipTests -Djacoco.skip=true -Dspotless.check.skip=true -Dcyclonedx.skipAttach=true \
    && cp target/onboarding-be.jar /src/app.jar

FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN apk upgrade --no-cache && addgroup -S app && adduser -S -G app -H -D app
WORKDIR /app
COPY --from=build --chown=app:app /src/app.jar /app/app.jar
USER app
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --retries=30 CMD wget -qO- http://127.0.0.1:${MANAGEMENT_SERVER_PORT:-8080}/actuator/health/liveness >/dev/null || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
