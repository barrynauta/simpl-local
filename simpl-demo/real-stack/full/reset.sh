#!/bin/bash
# Wipe the whole simpl-full stack: containers, volumes (postgres, T2 proxy certs) and the EJBCA keystore folder. Keeps certs/ (local CA).
# The keystore folder MUST go with the database: the kubectl shim answers "secret exists" when the files exist, so a fresh EJBCA database
# would skip creating the SuperAdmin keystore. Touches only the compose project simpl-full.
cd "$(dirname "$0")"
docker compose down -v --remove-orphans
rm -rf state/ejbca-out
rm -rf state/agents
rm -rf state/offboarding
