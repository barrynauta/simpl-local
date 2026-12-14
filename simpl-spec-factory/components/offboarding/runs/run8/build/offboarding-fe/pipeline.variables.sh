#!/bin/sh
# Read by the shared Simpl GitLab CI pipeline (the template lives outside this repository).
export PROJECT_NAME="offboarding-fe"
export PROJECT_TYPE="node"
export PACKAGE_MANAGER="yarn"
export NODE_VERSION="24"
export BUILD_COMMAND="yarn build"
export TEST_COMMAND="yarn test --coverage"
export LINT_COMMAND="yarn lint"
export DOCKERFILE_PATH="Dockerfile"
export HELM_CHART_PATH="charts/offboarding-fe"
export SONAR_ENABLED="true"
