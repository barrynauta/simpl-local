FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
# Alpine packages upgraded at build time; packages the JRE does not need are removed (SECURITY-SCAN.md).
RUN apk upgrade --no-cache \
    && (apk del --no-cache gnupg gpg gnupg-keyboxd sqlite-libs ssl_client >/dev/null 2>&1 || true) \
    && addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY target/contract-manager.jar /app/app.jar
USER app
EXPOSE 8085
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-XX:+ExitOnOutOfMemoryError", "-jar", "/app/app.jar"]
