# SIMPL-5698: [UI] Applicant dataspace participant creates and submits an onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-04, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5698 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), willing to create an onboarding request

**I want** to

create and submit an onboarding request ([Onboarding request - SIMPL - Confluence (simplprogramme.eu)](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+request)) via a UI that is dynamically filled via the onboarding procedure template ([Onboarding procedure template - SIMPL - Confluence (simplprogramme.eu)](https://confluence.simplprogramme.eu/display/SIMPL/Onboarding+procedure+template)) related to the applicant participant type

**So that**

I can initiate the onboarding process by having my onboarding request saved/stored on the Public Dataspace Onboarding Site

Acceptance Criteria:\
# Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type, then the UI dynamically fills the onboarding request form with the corresponding onboarding procedure template related to the selected participant type.\
# Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type and submits the documents provided by the onboarding procedure template specification, then the onboarding request is successfully created and stored in the Public Dataspace Onboarding Site.\
# Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type but does not provide all the required documents specified by the onboarding procedure template for the selected participant type, then the system does not allow to submit the request.\
# Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user submits an onboarding request with all the required documents specified by the onboarding procedure template for the selected participant type, then the UI displays a confirmation message indicating that the onboarding request has been successfully created and submitted.\
# Given that the user responsible for onboarding an applicant dataspace participant is logged in to the Public Dataspace Onboarding Site, and the UI for creating an onboarding request is available, when the user selects a participant type but the corresponding onboarding procedure template does not exist or there is an error loading it, then the UI displays a message stating that "No onboarding procedure is defined for the selected participant type at the moment," and the onboarding process is halted, preventing the user from submitting the request.
