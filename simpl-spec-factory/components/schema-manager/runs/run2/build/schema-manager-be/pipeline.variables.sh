#!/usr/bin/env bash
# SPDX-License-Identifier: EUPL-1.2
# Variables read by the CI pipeline.
export PROJECT_NAME="schema-manager-be"
export PROJECT_RELEASE_VERSION="2.0.0"
export BUILD_TOOL="maven"
export JAVA_VERSION="21"
export TEST_COMMAND="./mvnw -B verify"
export DOCKERFILE="Dockerfile"
export HELM_CHART_DIR="charts"
export OPENAPI_FILE="openapi/openapi.yaml"
