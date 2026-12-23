FROM maven:3.9-eclipse-temurin-25-alpine@sha256:781f1da87cd3d142e66e47cc149c4582a652fb7f574648206d1e956170c0dc90 AS build
WORKDIR /build
COPY .mvn .mvn
COPY pom.xml .
COPY openapi openapi
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -U package -Dmaven.test.skip=true \
    && java -Djarmode=tools -jar target/dome-bridge.jar extract --destination target/app

FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
RUN apk upgrade --no-cache && adduser -D -H -u 10001 bridge
WORKDIR /app
COPY --from=build /build/target/app/lib lib
COPY --from=build /build/target/app/dome-bridge.jar .
USER 10001
EXPOSE 8080 8081
HEALTHCHECK --interval=2s --timeout=3s --start-period=60s --retries=10 CMD wget -q -O /dev/null http://localhost:8081/actuator/health/readiness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=55", "-XX:+ExitOnOutOfMemoryError", "-jar", "dome-bridge.jar"]
