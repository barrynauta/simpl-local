# SIMPL-5152: [API] Adding a comment to an onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-23, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5152 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

a user responsible for onboarding an applicant dataspace participant or a dataspace governance authority user with the _Tier2 authorization operator_ role

**I want** to

via an API, add a comment to an onboarding request ([Onboarding request - SIMPL - Confluence (t-systems.net)](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+request)) that is not yet approved or rejected

**So that**

I can leave communication regarding the onboarding request

Acceptance Criteria:\
# Given that the user is authorized to add comments (either a user responsible for onboarding an applicant dataspace participant or a dataspace governance authority user with the NOTARY role), and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then the response status code is 200 OK.\
# Given that the user is authorized to add comments, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then the comment is successfully added to the onboarding request and is visible on the onboarding request.\
# Given that the user is not authorized to add comments, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then the response status code is 403 Forbidden.\
# Given that the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with an invalid or non-existent onboarding request ID, then the response status code is 404 Not Found.\
# Given that the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with an empty or null comment, then the response status code is 400 Bad Request, and the response body includes an error message indicating that the comment is required.\
# Given that the user is authorized to add comments, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment with a valid onboarding request ID and a comment, then:\
## The timestamp of the comment is set to the current timestamp.\
## The author of the comment is set to the username of the user who sent the PATCH request.\
## The content of the comment is set to the comment provided in the request body.\
## The comment is added to the onboarding request and is visible in the correct order (newest comment first).\
# Given that the user is a user responsible for onboarding an applicant dataspace participant, and the API endpoint for adding a comment to an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id}/comment to add a comment to an onboarding request that is not their own, then the response status code is 403 Forbidden.
