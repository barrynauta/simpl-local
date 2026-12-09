# SIMPL-5594: [UI] Dataspace participant downloads credentials
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-10-02, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-5594 (collected 2026-12-09)

## Description and acceptance criteria

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page, after submitting a CSR for my approved onboarding request

**I want** to

download the credentials from the summary page

**So that**

I can update the credentials in my agent

Acceptance Criteria:\
# Given that the user is logged in to the Public Dataspace Onboarding Site and navigating the onboarding request summary page, when the onboarding request is approved, the Certificate Signing Request (CSR) has been uploaded and the participant's credentials have been renewed, then the page displays a "Download Credentials" button, allowing the user to download the credential\
# Given that the onboarding request is approved, and the participant's credentials have been renewed, when the user clicks the "Download Credentials" button, then the latest renewed credential is downloaded.\
# Given that the onboarding request is either pending or rejected, or the CSR has not been uploaded, then the "Download Credentials" button is not displayed on the onboarding request summary page.\
# Given that the user clicks the "Download Credentials" button, when the system successfully retrieves the credential, then the credential file is downloaded, and a success message is displayed to the user.
