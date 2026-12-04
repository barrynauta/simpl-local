# SIMPL-5693: [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding requests
- Status: DevTeam PBI is ready for Implementation check
- Type: Story
- Created: 2024-10-04, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5693 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the Tier 2 authorization operator (NOTARY) role in the Dataspace Governance Authority

**I want** to

set the expiration timeframe of an Onboarding request. This will enable changing the expiration timeframe for customizing it for each onboarding request.

This action is performed via the CRUD interface realized in the SIMPL-5236

**So that**

I can manage the Onboarding request expiration timeframe

Acceptance criteria:\
# Given that the user is logged in with the NOTARY or is a user responsible for onboarding an applicant dataspace participant, and the API endpoint for updating an onboarding request is available, when the user sends a PATCH request to /onboarding-request/{id} with the required parameters, then the response status code is 200 OK, and the response body contains the updated onboarding request's details.\
# Given that the user is logged in with the NOTARY, and the API endpoint for retrieving all onboarding requests is available, when the user sends a GET request to /onboarding-request, then the response status code is 200 OK, and the response body contains a list of all onboarding requests.\
# Given that the user is a user responsible for onboarding an applicant dataspace participant, and the API endpoint for retrieving all onboarding requests is available, when the user sends a GET request to /onboarding-request, then the response status code is 200 OK, and the response body contains a list of only their own onboarding requests.\
# Given that the user is logged in without the NOTARY role and is not a user responsible for onboarding an applicant dataspace participant, and the API endpoint is available, when the user sends a request (GET, POST, PATCH, or DELETE) to any of the /onboarding-request endpoints, then the response status code is 403 Forbidden, and the response body contains an error message indicating insufficient permissions.\
# Given that the user is a user responsible for onboarding an applicant dataspace participant, and the API endpoint for retrieving or modifying an onboarding request that does not belong to them is available, when the user sends a request (GET, POST, PATCH, or DELETE) to the endpoint, then the response status code is 403 Forbidden, and the response body contains an error message indicating insufficient permissions.
