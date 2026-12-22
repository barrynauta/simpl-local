FROM maven:3.9-eclipse-temurin-25-alpine@sha256:781f1da87cd3d142e66e47cc149c4582a652fb7f574648206d1e956170c0dc90 AS build
WORKDIR /build
COPY .mvn .mvn
COPY pom.xml .
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -q -B package

FROM eclipse-temurin:25-jre-alpine@sha256:69c2a26e9894016e274c880fa542956d005b3755f84db765145185e87405bd89
RUN apk upgrade --no-cache && adduser -D -H -u 10001 stub
WORKDIR /app
COPY --from=build /build/target/lib lib
COPY --from=build /build/target/stubs.jar lib/
USER 10001
EXPOSE 8080
HEALTHCHECK --interval=2s --timeout=2s --start-period=30s --retries=10 CMD wget -q -O /dev/null http://localhost:8080/__admin/stub/state || exit 1
ENTRYPOINT ["java", "-Xmx192m", "-cp", "lib/*", "eu.europa.ec.simpl.domebridge.stubs.StubServer"]
