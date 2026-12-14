#!/bin/bash
# Seeds what a fresh stack lacks. Idempotent: run it as often as you like.
#   1. known passwords for the preconfigured authority users e.j (T2IAA_M) and m.t (NOTARY); the realm file has only hashes
#   2. an applicant account in realm onboarding (stands in for the self-registration page, which needs the UI)
#   3. one onboarding procedure template for participant type CONSUMER, with one PDF document template
#      and the identity attributes CONSUMER and DATA_SEARCHER (both come from SAP's built-in seeding)
# SWAP COPY (experiments/swap/adapted): template create body carries identityAttributes (build D17 as amended O52: required).
# Needs: curl, jq. Services must be up. Copied from ../../iaa/seed.sh; the new Users and Roles syncs the realm users itself.
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd)
cd "$HERE"
. "$HERE/lib.sh"

wait_for() { # name url
  for _ in $(seq 1 90); do curl -fsS -m 3 "$2" 2>/dev/null | grep -q UP && return 0; sleep 3; done
  echo "timeout waiting for $1 ($2)" >&2; return 1
}
wait_for onboarding-be "$ONB/actuator/health"
wait_for identity-provider-be "$IDP/actuator/health"
wait_for security-attributes-provider-be "$SAP/actuator/health"
wait_for users-roles-be "$UR/actuator/health"

AT=$(admin_token)
H=(-H "Authorization: Bearer $AT")

set_password() { # realm username password
  local id
  id=$(curl -fsS "${H[@]}" "$KCADM/admin/realms/$1/users?username=$2&exact=true" | jq -r '.[0].id')
  curl -fsS -o /dev/null -X PUT "${H[@]}" -H 'Content-Type: application/json' \
    -d "{\"type\":\"password\",\"value\":\"$3\",\"temporary\":false}" "$KCADM/admin/realms/$1/users/$id/reset-password"
}
echo "seed: passwords for $MANAGER_USER and $NOTARY_USER in realm authority"
set_password authority "$MANAGER_USER" "$DEMO_PASSWORD"
set_password authority "$NOTARY_USER" "$DEMO_PASSWORD"

echo "seed: applicant $APPLICANT_EMAIL in realm onboarding"
if [ "$(curl -fsS "${H[@]}" "$KCADM/admin/realms/onboarding/users?username=$APPLICANT_EMAIL&exact=true" | jq length)" = 0 ]; then
  # credentials in the create call are ignored (password policy path), so the password is set in a second call
  curl -fsS -o /dev/null -X POST "${H[@]}" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$APPLICANT_EMAIL\",\"email\":\"$APPLICANT_EMAIL\",\"firstName\":\"Aliza\",\"lastName\":\"Clay\",\"enabled\":true,\"emailVerified\":true}" \
    "$KCADM/admin/realms/onboarding/users"
fi
set_password onboarding "$APPLICANT_EMAIL" "$APPLICANT_PASSWORD"

echo "seed: onboarding procedure template"
EJ=$(token authority "$MANAGER_USER" "$DEMO_PASSWORD")
DESC="Consumer onboarding (phase A)"
if [ "$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates" | jq --arg d "$DESC" '[.[]|select(.description==$d)]|length')" = 0 ]; then
  PT=$(curl -fsS "$ONB/v1/participantTypes" | jq -r '.[]|select(.value=="CONSUMER").id')
  MIME=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/mimeTypes" | jq -r '.content[]|select(.value=="application/pdf").id')
  TPL=$(curl -fsS -X POST -H "Authorization: Bearer $EJ" -H 'Content-Type: application/json' "$ONB/v1/onboardingProcedureTemplates" -d "{
    \"description\":\"$DESC\",
    \"participantType\":{\"id\":\"$PT\"},
    \"expirationTimeframe\":30,\"expirationTimeframeTimeUnit\":\"DAY\",
    \"applicationInstructions\":\"Upload the company registration extract (PDF).\",
    \"identityAttributes\":[{\"code\":\"CONSUMER\"},{\"code\":\"DATA_SEARCHER\"}],
    \"documentTemplates\":[{\"name\":\"Company extract\",\"description\":\"Company registration extract\",\"mandatory\":true,\"type\":\"UPLOAD\",\"mimeType\":{\"id\":\"$MIME\"}}]
  }" | jq -r .id)
  # identity attributes are not taken from the create call, they have their own endpoint
  curl -fsS -o /dev/null -X PUT -H "Authorization: Bearer $EJ" -H 'Content-Type: application/json' \
    "$ONB/v1/onboardingProcedureTemplates/$TPL/identityAttributes" -d '[{"code":"CONSUMER"},{"code":"DATA_SEARCHER"}]'
  echo "seed: created template $TPL"
else
  echo "seed: template exists"
fi
echo "seed: done"
