# SIMPL-5691: [API] Dataspace Governance Authority sets an expiration timeframe for an Onboarding procedure template
- Status: DevTeam PBI is ready for Implementation check
- Type: Story
- Created: 2024-10-04, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5691 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier 2 authorization manager_ (T2IAA_M) role in the Dataspace Governance Authority

**I want** to

set the expiration timeframe of an Onboarding procedure template giving a default value for each participant type for participants to react to requests regarding the onboarding requests. After the time expires the onboarding request will be rejected.

This action is performed via the CRUD interface realized in the SIMPL-5114

**So that**

I can manage the Onboarding procedure template expiration timeframe

Acceptance Criteria:\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for retrieving an onboarding procedure template by ID is available, when the user sends a GET request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with the required ID, then the response status code is 200 OK, and the response body contains the onboarding procedure template's details.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for updating an onboarding procedure template is available, when the user sends a PUT request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId} with the required payload, then the response status code is 200 OK, and the response body contains the updated onboarding procedure template’s details.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for deleting an onboarding procedure template is available, and there are no related entities in “Validation rule”, “Document template”, “Identity attribute”, or “Onboarding requests”, when the user sends a DELETE request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId}, then the response status code is 204 No Content, and the specified onboarding procedure template is removed.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for creating an onboarding procedure template is available, when the user sends a POST request to /onboardingProcedureTemplates with the required parameters, then the response status code is 201 Created, and the response body contains the newly created onboarding procedure template's details.\
# Given that the user is logged in with the T2IAA_M role, and the API endpoint for retrieving all onboarding procedure templates is available,\
**When** the user sends a GET request to /onboardingProcedureTemplates,\
**Then** the response status code is 200 OK, and the response body contains a list of all onboarding procedure templates with their respective onboardingProcedureTemplateId.\
# Given that the user is logged in without the T2IAA_M role, when the user attempts to send any request (GET, POST, PUT, or DELETE) to /onboardingProcedureTemplates endpoints, then the response status code is 403 Forbidden, and the response body contains an error message indicating insufficient permissions.\
# Given that the user is logged in with the T2IAA_M role, and the onboarding procedure template has related entities in “Validation rule”, “Document template”, “Identity attribute”, or “Onboarding requests”,\
when the user sends a DELETE request to /onboardingProcedureTemplates/{onboardingProcedureTemplateId},\
then the response status code is 409 Conflict, and the onboarding procedure template is not removed.
