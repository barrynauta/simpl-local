# SIMPL-8226: [UI] Governance Authority executes validation rules manually in case of Error
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-12-04, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-8226 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier2 authorization operator (NOTARY)_ role viewing the information page of a specific onboarding request in the IN REVIEW status with some rules in the ERROR status

**I want** to

be able to reprocess the rules in ERROR status

**So that**

I can re-execute the validations and verify the updated status, in case the temporary technical issues that caused the errors have been resolved.

Acceptance Criteria\
# GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND some validation rule executions have terminated with an ERROR WHEN I navigate to the Documents tab of an onboarding request THEN I should see a "Retry Failed Rules" and by clicking it I should see that the onboarding request goes back to the EVALUATING status AND the failed rules are "IN PROGRESS"\
# GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND all the rules have terminated with SUCCESS or FAULT WHEN I navigate to the Documents tab of an onboarding request THEN I should NOT see the "Retry Failed Rules" button\
# GIVEN I am logged in as Tier2 Authorization Operator (NOTARY) AND the onboarding request is in IN REVIEW status AND there are no rules defined for the onboarding request documents WHEN I navigate to the Documents tab of an onboarding request THEN I should NOT see the "Retry Failed Rules" button
