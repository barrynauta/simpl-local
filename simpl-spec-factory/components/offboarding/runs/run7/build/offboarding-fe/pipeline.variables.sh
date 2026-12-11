#!/bin/sh
# Read by the shared GitLab CI pipeline (the template itself lives outside this component).
export COMPONENT_NAME="offboarding-fe"
export COMPONENT_TYPE="frontend"
export PACKAGE_MANAGER="yarn"
export NODE_VERSION="24"
export BUILD_COMMAND="yarn build"
export TEST_COMMAND="yarn test:cov"
export LINT_COMMAND="yarn lint"
export COVERAGE_REPORT="coverage/lcov.info"
export DOCKERFILE_PATH="Dockerfile"
export HELM_CHART_PATH="charts"
export IMAGE_PORT="8080"
