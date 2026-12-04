# SIMPL-6284: [UI] Applicant submits onboarding request for review
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-17, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-6284 (collected 2026-12-02)

## Description and acceptance criteria

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page in state IN PROGRESS

**I want** to

be able to submit an onboarding request for approval after having uploaded the mandatory documents

**So that**

the request transitions to the IN REVIEW state and the Governance Authority NOTARY knows that a review session can start

Acceptance Criteria:\
**Given** that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site with role APPLICANT, navigating to the onboarding request summary page of a request, if the status of the request is IN PROGRESS there should be a button "Submit".\
**Given** the presence of the "Submit" button, when I click on the button, the system should prompt me to confirm the action before proceeding.\
**Given** that I confirm the action by clicking on the "Submit" button the system should process the action and update the status of the request accordingly (from IN PROGRESS to IN REVIEW).\
**Given** that I have submitted the onboarding request, the system should provide clear feedback confirming the action taken and display the updated status of the request on the detailed information page.\
**Given** that the onboarding request does not contain all mandatory documents, the "Submit" button should be visible but disabled\
**Given** that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding (APPLICANT), and the onboarding request is IN PROGRESS I should see the expiration date of the request and recognize that I need to submit the request to the Governance authority to initiate the review process.\
**Given** that the onboarding request is not in status IN PROGRESS, the "Submit" button should be visible but disabled, so that I cannot submit a request while the status is IN REVIEW, APPROVED or REJECTED.\
**Given** that the onboarding request is not in status IN PROGRESS, the sections to add comments, to submit new documents should be disabled so that I cannot add new resource while the request is IN REVIEW, APPROVED or REJECTED.
