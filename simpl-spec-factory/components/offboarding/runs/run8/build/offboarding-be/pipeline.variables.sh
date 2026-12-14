#!/bin/sh
# Read by the shared GitLab CI pipeline (the template itself lives outside this component).
export COMPONENT_NAME="offboarding-be"
export COMPONENT_TYPE="backend"
export BUILD_TOOL="maven"
export JAVA_VERSION="21"
export BUILD_COMMAND="./mvnw -B package -DskipTests"
export TEST_COMMAND="./mvnw -B verify"
export COVERAGE_REPORT="target/site/jacoco/jacoco.xml"
export DOCKERFILE_PATH="Dockerfile"
export HELM_CHART_PATH="charts"
export OPENAPI_PATH="openapi/offboarding-v1.yaml"
export IMAGE_PORT="8080"
export MANAGEMENT_PORT="8081"
