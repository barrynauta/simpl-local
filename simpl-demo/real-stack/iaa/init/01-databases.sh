#!/bin/bash
# One database and one owner per service, name = user = password, as the chart defaults do
# (onboarding-be charts/values.yaml db:, users-roles-be charts/values.yaml db:, SAP and IdP values.yaml datasource).
# Runs once, on first start of an empty data dir.
set -e
for db in onboarding identityprovider securityattributesprovider usersroles keycloak; do
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -c "CREATE ROLE $db LOGIN PASSWORD '$db'"
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE $db OWNER $db"
done
