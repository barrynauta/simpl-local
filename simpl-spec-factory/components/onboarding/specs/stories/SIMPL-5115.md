# SIMPL-5115: [API] Management API for mime types
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-23, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5115 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier 2 authorization manager_ role in the Dataspace Governance Authority

**I want** to

via an API, use a CRUD interface ([CRUD Interface - SIMPL - Confluence (t-systems.net)](https://confluence.simplprogramme.eu/display/SIMPL/CRUD+Interface) for the mime types needed in the definition of the onboarding procedure template ([Onboarding procedure template - SIMPL - Confluence (t-systems.net)](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+procedure+template)).

**So that**

I can manage the mime types definition

Acceptance Criteria:\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for reading a mime type by its description is available, when the user sends a GET request to /mime-type/{id} with the required parameter, then the response status code is 200 OK, and the response body contains the requested mime type's details.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for updating a mime type is available, when the user sends a PUT request to /mime-type/{id} with the required parameters, then the response status code is 200 OK, and the response body contains the updated mime type's details.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for deleting a mime type is available, when the user sends a DELETE request to /mime-type/{id} with the required parameter, then the response status code is 204 No Content, and the mime type is removed.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for creating a mime type is available, when the user sends a POST request to /mime-type with the required parameters, then the response status code is 201 Created, and the response body contains the newly created mime type's details.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for retrieving all mime types is available, when the user sends a GET request to /mime-type, then the response status code is 200 OK, and the response body contains a list of all mime types.\
# Given that the user is logged in without the T2IAA_M role, and the API endpoint is available, when the user sends a request (GET, POST, PUT, or DELETE) to any of the /mime-type endpoints, then the response status code is 403 Forbidden, and the response body contains an error message indicating insufficient permissions.
