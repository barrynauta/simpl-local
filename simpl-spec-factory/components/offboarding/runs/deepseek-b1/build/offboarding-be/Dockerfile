# Build stage: compile and package the Offboarding service with Maven.
FROM maven@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
WORKDIR /build

# Resolve dependencies first so a code-only change does not re-download the world.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline -DskipTests

COPY src ./src
RUN mvn -q -B package -DskipTests

# Runtime stage: a slim JRE only.
FROM eclipse-temurin@sha256:29a28010cbba870b62ada5c495c258393aef8476c9ba886059de4901024bbd6b
WORKDIR /app

# Run as a non-root user (OWASP-05, MACH-08).
RUN groupadd -r offboarding && useradd -r -g offboarding offboarding
COPY --from=build /build/target/offboarding-be-*.jar /app/offboarding-be.jar

USER offboarding
EXPOSE 8080 8081
ENTRYPOINT ["java", "-jar", "/app/offboarding-be.jar"]
