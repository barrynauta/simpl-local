# SIMPL-6362: [API] Governance Authority executes validation rules manually in case of Error
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-18, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6362 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier2 authorization operator (NOTARY)_ role

**I want** to

Via API, be able to retry the evaluation of the rules in ERROR state when the onboarding request is in the IN REVIEW state

**So that**

The onboarding request goes back to the EVALUATING status and some errors that may have been temporary will disappear and the rules complete with FAULT or SUCCESS status

Acceptance Criteria\
# Given that I am a dataspace governance authority user with the _Tier2 authorization operator (NOTARY)_ role viewing and the onboarding request is IN REVIEW and there are some rules in ERROR state WHEN I POST /onboardingRequests/{id}/evaluateFaultRules THEN I receive a 204 No content response and the Onboarding Request status becomes EVALUATING\
# Given that I am a dataspace governance authority user with the Tier2 authorization operator (NOTARY) role, and the onboarding request is in IN REVIEW state, and there are no validation rule executions in ERROR (FAULT) state, when I POST /onboardingRequests/{id}/evaluateFaultRules then I receive a 400 Bad Request response, and the response contains the error message "Validation rule executions in FAULT status not found"
