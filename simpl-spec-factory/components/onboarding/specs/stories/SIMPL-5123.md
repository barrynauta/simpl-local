# SIMPL-5123: [API] Creating an onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-23, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5123 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant

**I want** to

via an API, creating an onboarding request ([Onboarding request - SIMPL - Confluence (t-systems.net)](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+request)) using the onboarding procedure template ([Onboarding procedure template - SIMPL - Confluence (t-systems.net)](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+procedure+template)). The selection of the onboarding procedure template is done by the participant type selected during the creation of the temporary credentials in the Dataspace Governance Authority

**So that**

I can launch the onboarding procedure for the applicant dataspace participant

Acceptance Criteria:\
# Given that the user responsible for onboarding an applicant dataspace participant, and the API endpoint for creating an onboarding request is available, when the user sends a POST request to /onboarding-request with the related onboarding procedure template actualized with proper documents, then the response status code is 201 Created.\
# -Given that the user responsible for onboarding an applicant dataspace participant has selected a participant type during the creation of the temporary credentials, and the API endpoint for creating an onboarding request is available, when the user sends a POST request to /onboarding-request, and the request body is not including all the required documents specified by the onboarding procedure template for the selected participant type, then the response status code is 400 Bad Request and the response body includes an error message indicating the missing or incomplete documents.-\
# Given that the user responsible for onboarding an applicant dataspace participant, and the API endpoint for creating an onboarding request is available, when the user sends a POST request to /onboarding-request with the related onboarding procedure template actualized with proper documents, then the onboarding request is created in the database with the correct status and associated with the corresponding participant type and temporary credentials.
