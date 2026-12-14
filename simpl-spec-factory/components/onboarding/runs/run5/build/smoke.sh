#!/usr/bin/env bash
# Smoke test through the gateway (see scripts/smoke.py). Needs a running stack: bash stack.sh up
set -euo pipefail
cd "$(dirname "$0")"
exec python3 scripts/smoke.py "$@"
