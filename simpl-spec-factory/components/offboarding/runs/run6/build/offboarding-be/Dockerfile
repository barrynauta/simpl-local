# Runtime image of offboarding-be. The jar is built by Maven before (./mvnw package, called by stack.sh up), because
# the Simpl libraries come from the build machine's Maven repository.
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN apk upgrade --no-cache && (apk del --no-cache sqlite-libs || true) && addgroup -S app && adduser -S -G app -u 10001 app
WORKDIR /app
COPY target/offboarding-be.jar /app/app.jar
USER 10001
EXPOSE 8080 8081
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=5s --timeout=3s --retries=20 CMD wget -qO- http://localhost:8081/health/readiness >/dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
