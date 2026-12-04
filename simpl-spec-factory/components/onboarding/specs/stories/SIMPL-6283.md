# SIMPL-6283: [UI] Governance Authority asks for a revision of the onboarding request to the Applicant
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-17, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6283 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

dataspace governance authority user with the _Tier2 authorization operator (NOTARY)_ role viewing the information page of a specific onboarding request with status IN REVIEW, willing to request new documents from the applicant

**I want** to

be able to request a revision of the onboarding request and change the status of the onboarding request to IN PROGRESS

**So that**

the updated status (IN PROGRESS) is shown when displaying the onboarding request (for DS Governance Authority users and for the applicant) and the Applicant immediately realizes that actions have to be taken on their side

Acceptance Criteria:\
# Given that I am a dataspace governance authority user with the NOTARY role, when I am viewing the detailed information page for a specific onboarding request in the onboarding administration dashboard, if the status is IN REVIEW there should be a button "Request Revision".\
# Given the presence of the *"Request Revision"* buttons, when I click on the button, the system should prompt me to confirm the action before proceeding.\
# Given that I confirm the action by clicking on the *"Request Revision"* button the system should process the action and update the status of the request accordingly.\
# Given that I have requested a revision, the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.\
# Given that the onboarding request is not in status IN REVIEW, the "Request Revision" button should be visibile but disabled\
# Given that the onboarding request is not in status IN REVIEW the NOTARY cannot insert new comments or request for new documents.
