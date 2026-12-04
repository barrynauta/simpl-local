# SIMPL-4637: [UI] Onboarding request summary page
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-13, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-4637 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), after submitting the onboarding request, navigating to the onboarding request summary page

**I want** to

see the content and the status of my onboarding request.

The information provided is:\
* participant type specified\
* status of the onboarding request\
* link to CSR ([Certificate Signing Request](https://confluence.simplprogramme.eu/x/EUobAQ)) document, if the onboarding request is approved and the user uploaded, with subject information shown for better readability (nothing if is pending, rejected or the CSR is not uploaded)\
* Dataspace Authority username that manages the onboarding request\
* last update date of the onboarding request\
* the link to download the credentials, if the onboarding request is approved and CSR is uploaded (nothing if is pending or rejected and CSR is not uploaded)\
* the reason for the rejection, if the onboarding request is rejected (nothing if is pending or approved)\
* the complete list of additional documents: the ones requested during the onboarding request creation and the ones requested during the onboarding review process

**Then** I can submit a _rich text_ comment to trace any communication I have to send to Dataspace Governance Authority users with _Tier 2 authorization operator_ role (using the [eUI Discussion Thread](https://eui.ecdevops.eu/eui-showcase-ux-components-19.x/style-guide/components/eui-discussion-thread) component).

**So that**

anytime I manage the onboarding request details and further interactions

Acceptance Criteria:\
# Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant, when I navigate to the onboarding request summary page, I should see the onboarding request summary page with the following information:\
## Participant type specified\
## Status of the onboarding request ("in progress", "approved", "rejected")\
## Link to the CSR document, if the onboarding request is approved and the user uploaded, with subject information shown for better readability (nothing if is pending, rejected or the CSR is not uploaded)\
## Dataspace Authority username that manages the onboarding request (if any)\
## Last update date of the onboarding request\
## The complete list of additional documents: the ones requested during the onboarding request creation and the ones requested during the onboarding review process\
# Given that I am viewing the onboarding request summary page, if the onboarding request is approved and the CSR is uploaded, I should see a link to download the credentials.\
# Given that I am viewing the onboarding request summary page, if the onboarding request is rejected, I should see the reason for the rejection.\
# Given that I am viewing the onboarding request summary page, I should see a text input field and a submit button to allow me to submit a rich text comment to trace any communication related to the onboarding request.\
# Given that I have submitted a comment, when I save the comment, I should see the comment displayed below the onboarding request details with a timestamp.
