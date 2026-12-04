# SIMPL-5504: [API] Dataspace Governance Authority approves an onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-01, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5504 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the Tier2 authorization operator (NOTARY) role willing to approve an onboarding request not yet approved

**I want** to

via an API, approve an onboarding request

**So that**

the applicant participant is able to conclude the onboarding of his/her agent

Acceptance Criteria:\
# Given that the user is logged in with the NOTARY role, and the API endpoint for approving an onboarding request is available, when the user sends a POST request to /onboarding-request/{id}/approve for an onboarding request with the status new, the response status code is 200 OK, and the onboarding request is updated to the approved status.\
# Given that the user attempting to approve the onboarding request is not assigned the NOTARY role, when they attempt to send a POST request to approve the request, the response status code is 403 Forbidden.\
# Given that the onboarding request had already been approved or rejected, when the user sends a POST request to approve the request, the response status code is 400 Bad Request.\
# Given that the specified onboarding request ID does not exist, when the user sends a POST request to /onboarding-request/{id}/approve, the response status code is 404 Not Found.\
# Given that the onboarding request is approved, no further changes can be made to its status. The response status code is 200 OK.
