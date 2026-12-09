#!/bin/bash
# Phase 5: the mTLS client certificate of the Off-boarding service (the "GA credential" of interface I10, ARCHITECTURE.md section 5).
# The authority's own credential is held by its Authentication Provider and its private key is not exported, so a second certificate from the same CA is enrolled
# straight at EJBCA with the SuperAdmin keystore that the Identity Provider uses (the same REST call as identity-provider-be v3.0.5 EjbcaClientImpl.enroll:
# pkcs10enroll with ca OnBoardingCA, profile "Onboarding TLS Profile", end entity profile "Onboarding End Entity", app-values/identity-provider/values.yaml:24-27).
# Idempotent: does nothing when state/offboarding/ga-client.pem exists (delete the folder to enroll a new one).
# Output in state/offboarding/: ga-client.pem (leaf + OnBoardingCA), ga-client.key (PKCS8), ca.pem (SimplCA, the trust anchor of the Off-boarding service for agents).
set -euo pipefail
cd "$(dirname "$0")/.."
OUT=state/offboarding; mkdir -p $OUT; chmod 777 $OUT
[ -f $OUT/ga-client.pem ] && [ -f $OUT/ga-client.key ] && [ -f $OUT/ca.pem ] && { echo "ga-cert: already there"; exit 0; }
docker run --rm --network simpl-full_full -v "$PWD/state/ejbca-out:/ks:ro" -v "$PWD/$OUT:/out" -v "$PWD/offboarding/ga_cert.py:/ga_cert.py:ro" python:3.13-alpine \
  sh -c 'apk add --no-cache openssl curl >/dev/null && python /ga_cert.py'
chmod 644 $OUT/*
