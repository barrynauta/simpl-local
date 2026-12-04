# SIMPL-4650: [UI] Applicant dataspace participant fill the request of more documents
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-13, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-4650 (collected 2026-12-02)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page of a request where a Dataspace Governance Authority user with _Tier2 authorization operator_ role requested more documents for an onboarding request

**I want** to

see in the summary page a section that shows the document descriptions and the submission form for those documents

**So that**

I satisfy the Dataspace Governance Authority request and I can continue with the onboarding process

Acceptance Criteria:\
# Given that I am a user responsible for onboarding an applicant dataspace participant, logged in to the Public Dataspace Onboarding Site, navigating to the onboarding request summary page of a request where a Dataspace Governance Authority user with Tier2 authorization operator role requested more documents for an onboarding request, I should see a section on the summary page that shows the document descriptions and the submission form for those documents.\
# Given that I am viewing the document descriptions and submission form, I should see a list of the documents requested by the Dataspace Governance Authority user, including the expected mime type and comment for each document.\
# Given that I am attempting to upload a document, the system should display only the documents that have the expected mime type, not permitting the upload of an unsupported document.\
# Given that I have successfully uploaded a document, the system should display that the document has been successfully uploaded by showing the upload date and the attachment name in the document upload section\
# Given that I have uploaded all the required documents, I should be able to submit the documents for review by the Dataspace Governance Authority user.\
# Given that I am attempting to upload a document with the correct mime type and something goes wrong during file upload, I should see an error message saying "Error uploading file, try again"
