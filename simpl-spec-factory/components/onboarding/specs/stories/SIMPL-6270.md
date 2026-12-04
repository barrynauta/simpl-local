# SIMPL-6270: [API] Governance Authority requests a revision of the onboarding request to the Applicant
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-16, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6270 (collected 2026-12-02)

## Description and acceptance criteria

**As a**

dataspace governance authority user with the _Tier2 authorization operator (NOTARY)_ role viewing the information page of a specific onboarding request with status IN REVIEW

**I want** to

via an API, be able to ask for a revision of the onboarding request after its submission and change the status of the onboarding request from IN REVIEW to IN PROGRESS according to the [onboarding request state machine diagram](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+Request+State+Machine)

**So that**

Further actions can be addressed by the APPLICANT and if not, stale onboarding requests that require an action by the APPLICANT can permanently be closed after the expiration timeframe (SIMPL-6248)

Acceptance Criteria\
# Given that the user is logged in with the NOTARY role, and the API endpoint for approving an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/request-revision for an onboarding request with the status IN REVIEW, the response status code is 200 OK, and the onboarding request is updated to the IN PROGRESS status.\
# Given that the user is logged in with the NOTARY role, and the API endpoint for approving an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/request-revision for an onboarding request with the status different from IN REVIEW, the response status code is 400 Bad Request with a message stating that the operation is not allowed.\
# Given that the user attempting to request information on the onboarding request is not assigned the NOTARY role, when they attempt to send a POST request to request information on the onboarding request, the response status code is 401 Unauthorized.\
# Given that the onboarding request had already been approved or rejected, when the user sends a POST request to /onboarding-request/{id}/request-revision, the response status code is 400 Bad Request.\
# Given that the specified onboarding request ID does not exist, when the user sends a POST request to /onboarding-request/{id}/request-revision, the response status code is 404 Not Found.
