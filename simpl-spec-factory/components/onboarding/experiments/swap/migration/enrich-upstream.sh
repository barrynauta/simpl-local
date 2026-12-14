#!/bin/bash
# Adds data to the UPSTREAM onboarding (debug port 52101) that the smoke runs never make, so that the migration has comments,
# a rejected request, a revision, an additional document and rule executions to carry over.
# Runs against upstream only, before the snapshot. The validation rule it adds is deleted again at the end, so later smoke runs
# (which expect submit to give IN_REVIEW at once) are not affected; its executions stay on the request.
set -euo pipefail
FULL=${FULL:-/Users/barrynauta/wt-offb/simpl-demo/real-stack/full}
. "$FULL/phase-b/lib.sh"
code() { echo "$1" | tail -n1; }
body() { echo "$1" | sed '$d'; }
MT=$(token authority m.t "$DEMO_PASSWORD"); EJ=$(token authority e.j "$DEMO_PASSWORD"); AP=$(token onboarding "$APPLICANT_EMAIL" "$APPLICANT_PASSWORD")
TPL=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates" | jq -r '[.[]|select(.description=="Consumer onboarding (phase A)")][0].id')
MIME=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/mimeTypes" | jq -r '.content[]|select(.value=="application/pdf").id')
B64=$(base64 < "$FULL/test-data/ValidDoc.pdf" | tr -d '\n')
TS=$(date +%s)
new_req() { # organization -> request id (created, document uploaded)
  local R REQ DOC
  R=$(api POST "$ONB/tier1/v2/onboardingRequests" "$AP" "{\"applicant\":{\"firstName\":\"Aliza\",\"lastName\":\"Clay\",\"email\":\"$APPLICANT_EMAIL\"},\"onboardingProcedureTemplate\":{\"id\":\"$TPL\"},\"organization\":\"$1\"}")
  [ "$(code "$R")" = 201 ] || { echo "create failed: $R" >&2; exit 1; }
  REQ=$(body "$R" | jq -r .id); DOC=$(body "$R" | jq -r '.documents[0].id')
  api PATCH "$ONB/v1/onboardingRequests/$REQ/documents" "$AP" "{\"id\":\"$DOC\",\"filename\":\"ValidDoc.pdf\",\"content\":\"$B64\"}" >/dev/null
  echo "$REQ"
}
# A: revision with comments and an additional document
A=$(new_req "Migration Co $TS revision")
api POST "$ONB/v1/onboardingRequests/$A/submit" "$AP" >/dev/null
api POST "$ONB/v1/onboardingRequests/$A/comments" "$MT" '{"content":"Please add a copy of the passport of the legal representative."}' >/dev/null
api POST "$ONB/v1/onboardingRequests/$A/documents" "$MT" "{\"description\":\"Passport of the legal representative\",\"mimeType\":{\"id\":\"$MIME\"}}" >/dev/null
echo "A revision: $(code "$(api POST "$ONB/v1/onboardingRequests/$A/requestRevision" "$MT")")"
api POST "$ONB/v1/onboardingRequests/$A/comments" "$AP" '{"content":"I will upload it tomorrow."}' >/dev/null
# B: rejected with a cause and a comment
B=$(new_req "Migration Co $TS rejected")
api POST "$ONB/v1/onboardingRequests/$B/submit" "$AP" >/dev/null
api POST "$ONB/v1/onboardingRequests/$B/comments" "$MT" '{"content":"The extract is older than three months."}' >/dev/null
echo "B reject: $(code "$(api POST "$ONB/v1/onboardingRequests/$B/reject" "$MT" '{"rejectionCause":"Company extract out of date"}')")"
# C: a presence rule on the template (not for approval), a request evaluated against it, then the rule is deleted again
DT=$(curl -fsS -H "Authorization: Bearer $EJ" "$ONB/v1/onboardingProcedureTemplates/$TPL" | jq -r '.documentTemplates[0].id')
NOW=$(date -u +%Y-%m-%dT%H:%M:%SZ); LATER=$(date -u -v+1y +%Y-%m-%dT%H:%M:%SZ)
RULE=$(api POST "$ONB/v1/onboardingProcedureTemplates/$TPL/validationRules" "$EJ" "{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\",\"name\":\"Extract present\",\"description\":\"The company extract is uploaded\",\"validSince\":\"$NOW\",\"validTo\":\"$LATER\",\"active\":true,\"documentTemplate\":{\"id\":\"$DT\"},\"forApproval\":false,\"required\":true}")
echo "rule create: $(code "$RULE")"; RID=$(body "$RULE" | jq -r .id)
C=$(new_req "Migration Co $TS evaluated")
echo "C submit: $(body "$(api POST "$ONB/v1/onboardingRequests/$C/submit" "$AP")" | jq -r .status.value)"
for _ in $(seq 1 30); do s=$(curl -fsS -H "Authorization: Bearer $MT" "$ONB/v1/onboardingRequests/$C" | jq -r .status.value); [ "$s" != EVALUATING ] && break; sleep 2; done
echo "C status after evaluation: $s"
echo "rule delete: $(code "$(api DELETE "$ONB/v1/onboardingProcedureTemplates/$TPL/validationRules/$RID" "$EJ")")"
# D: left IN_PROGRESS without a document
R=$(api POST "$ONB/tier1/v2/onboardingRequests" "$AP" "{\"applicant\":{\"firstName\":\"Aliza\",\"lastName\":\"Clay\",\"email\":\"$APPLICANT_EMAIL\"},\"onboardingProcedureTemplate\":{\"id\":\"$TPL\"},\"organization\":\"Migration Co $TS open\"}")
echo "D create: $(code "$R")"
echo "requests A=$A B=$B C=$C D=$(body "$R" | jq -r .id)"
