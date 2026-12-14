# Runtime image of offboarding-be. The jar is built by Maven before (mvn package); no secret is baked in.
FROM eclipse-temurin:21-jre-alpine@sha256:5d7689f47d670aca766b9503a70bccc2d73b4eb9221ae8f714ae958313c4ce70
RUN addgroup -S app && adduser -S -G app -u 10001 app && apk upgrade --no-cache
WORKDIR /app
COPY target/offboarding-be.jar /app/offboarding-be.jar
USER 10001
EXPOSE 8080 8081
HEALTHCHECK --interval=5s --timeout=3s --retries=20 CMD wget -q -O /dev/null http://127.0.0.1:8081/health/liveness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Djava.security.egd=file:/dev/urandom", "-jar", "/app/offboarding-be.jar"]
