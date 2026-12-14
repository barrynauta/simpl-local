# Source it: exports MT (notary m.t) and EJ (manager e.j) tokens from the real Keycloak through the Tier 1 gateway.
FULL=${FULL:-/Users/barrynauta/wt-offb/simpl-demo/real-stack/full}
CA=$FULL/certs/ca.crt
. "$FULL/phase-b/lib.sh"
export MT=$(token authority m.t "$DEMO_PASSWORD") EJ=$(token authority e.j "$DEMO_PASSWORD")
export AP=$(token onboarding "$APPLICANT_EMAIL" "$APPLICANT_PASSWORD")
