#!/bin/bash
# Variant of run-story.sh: onboarding by script against the real R4.1 Identity Provider and Security Attributes Provider (compose project
# simpl-iaa, no UI), registry switch REGISTRY_SOURCE=iaa. Needs simpl-real, demo-offboarding and simpl-iaa up. Output also in demo/last-story-iaa.txt.
# Afterwards the default state is restored by running demo/run-story.sh or by removing real-stack/.env and `docker compose -p simpl-real up -d`.
D="$(cd "$(dirname "$0")" && pwd)"
python3 -I "$D/run-story-iaa.py" 2>&1 | tee "$D/last-story-iaa.txt"
exit "${PIPESTATUS[0]}"
