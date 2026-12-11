#!/bin/sh
# Read by the shared GitLab CI pipeline.
export COMPONENT_NAME="offboarding-be"
export PROJECT_NAME="offboarding-be"
export PROJECT_VERSION="1.0.0"
export COMPONENT_TYPE="backend"
export BUILD_TOOL="maven"
export JAVA_VERSION="21"
export BUILD_COMMAND="./mvnw verify"
export DOCKERFILE_PATH="Dockerfile"
export HELM_CHART_PATH="charts/offboarding-be"
export OPENAPI_PATH="openapi/offboarding-v1.yaml"
