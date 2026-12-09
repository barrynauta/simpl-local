#!/bin/sh
# Read by the shared GitLab CI pipeline.
export COMPONENT_NAME="offboarding-fe"
export COMPONENT_TYPE="frontend"
export BUILD_TOOL="yarn"
export NODE_VERSION="22"
export TEST_COMMAND="yarn test --coverage"
export DOCKERFILE_PATH="Dockerfile"
export HELM_CHART_PATH="charts"
export PROJECT_NAME="offboarding-fe"
export PROJECT_VERSION="0.1.0"
export BUILD_COMMAND="yarn install --frozen-lockfile && yarn build"
