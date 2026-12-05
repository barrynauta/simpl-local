#!/bin/bash
# Creates one database per service. Runs once, on first start of an empty data dir.
set -e
for db in fed_cat edc_provider edc_consumer schema_sync_provider schema_sync_consumer; do
  psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d postgres -c "CREATE DATABASE $db"
done
