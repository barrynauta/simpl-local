# SIMPL-7924: [API] Applicant submits onboarding request with validation rules for review
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-11-28, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-7924 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT),

**I want** to

via API, be able to submit the onboarding request with attached validation rules for approval and change the status of an onboarding request from IN PROGRESS to EVALUATING according to the [onboarding request state machine diagram](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+State+Machine) (v2)

**So that**

My onboarding request will be reviewed fully or partially through automated validation.

Acceptance Criteria\
# Given that I am a user responsible for onboarding (APPLICANT), and my newly created onboarding request IS in state IN PROGRESS, and at least one rule is set for one of the uploaded document, WHEN I POST `/onboardingRequests/{id}/submit` THEN I should receive an OK response with status 200 OK and the onboarding status is updated to EVALUATING\
# Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS in state IN PROGRESS, and a document with linked rules is updated WHEN I POST `/onboardingRequests/{id}/submit` THEN I should receive an OK response with status 204 No Content and the onboarding status is updated to EVALUATING\
# Given that I am a user responsible for onboarding (APPLICANT), and my onboarding request IS NOT in state IN PROGRESS WHEN I POST `/onboardingRequests/{id}/submit` THEN I should receive a 400 Bad request error with an "Operation not permitted" error message\
# GIVEN that I am a user responsible for onboarding (APPLICANT) AND a disabled validation rule is linked to a document of the onboarding template for my participant type WHEN I create the onboarding request THEN the disabled rule is not linked to the onboarding request documents and will not be evaluated during automated document validation
