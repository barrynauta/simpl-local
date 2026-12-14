# Environment variables a CI pipeline uses to build and verify the Offboarding service.
# Source this file before the build steps.

# Build
export JAVA_VERSION=21
export MAVEN_OPTS="-Dmaven.repo.local=${HOME}/.m2/repository"

# The store integration test needs a reachable Docker daemon (Testcontainers, E125).
export DOCKER_HOST="${DOCKER_HOST:-unix:///var/run/docker.sock}"

# The service is verified against these neighbours (see docker-compose.yml).
export OFFBOARDING_DB_URL="jdbc:postgresql://postgres:5432/offboarding"
export OFFBOARDING_DB_USER="offboarding"
export OFFBOARDING_DB_PASSWORD="offboarding-pw"

# Quality gate (Q106)
export LINE_COVERAGE_MIN=0.80
export MUTATION_SCORE_MIN=0.60
