#!/bin/bash
# One database and one owner per service, name = user = password (as iaa/init/01-databases.sh and the chart defaults do).
# Real names are <namespace tag>_<service> in a shared Zalando cluster (authority-iaa-chart v1.9.25 charts/templates/application.yaml:122-135,
# "externalDatabase.database: {{ namespaceTag.authority }}_keycloak"). The password of each is also seeded in OpenBao (openbao/seed.sh).
# Runs once, on first start of an empty data dir.
set -e
DBS="
auth_keycloak auth_ejbca auth_onboarding auth_identityprovider auth_securityattributesprovider auth_usersroles auth_authenticationprovider
prov_keycloak prov_usersroles prov_authenticationprovider prov_consentmanagement
cons_keycloak cons_usersroles cons_authenticationprovider cons_consentmanagement
fed_cat edc_provider edc_consumer schema_sync_provider schema_sync_consumer schema_manager
offboarding
"
for db in $DBS; do
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -c "CREATE ROLE $db LOGIN PASSWORD '$db'"
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE $db OWNER $db"
done
