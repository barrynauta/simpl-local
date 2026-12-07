#!/bin/bash
# Runs the participant story (onboarding, real stack, off-boarding) against running stacks. Output is also kept in demo/last-story.txt.
D="$(cd "$(dirname "$0")" && pwd)"
python3 -I "$D/run-story.py" 2>&1 | tee "$D/last-story.txt"
exit "${PIPESTATUS[0]}"
