#!/usr/bin/env bash
# SPDX-License-Identifier: EUPL-1.2
# Variables read by the CI pipeline.
export PROJECT_NAME="schema-manager-fe"
export PROJECT_RELEASE_VERSION="2.0.0"
export BUILD_TOOL="npm"
export NODE_VERSION="24"
export TEST_COMMAND="npm run test -- --coverage"
export FORMAT_CHECK_COMMAND="npm run format:check"
export DOCKERFILE="Dockerfile"
export HELM_CHART_DIR="charts"
