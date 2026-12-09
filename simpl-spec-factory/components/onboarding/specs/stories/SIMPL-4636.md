# SIMPL-4636: [UI] Applicant dataspace participant submits a credentials request for my approved onboarding request
- Status: Ready for DG Acceptance
- Type: Story
- Created: 2024-09-13, updated: 2026-12-01
- Source: https://jira.simplprogramme.eu/browse/SIMPL-4636 (collected 2026-12-09)

## Description and acceptance criteria

This story improves how onboarding request approval works: credentials will be created from an applicant's public key provided after approval. Related to SIMPL-264

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the approved onboarding request summary page

**I want** to

select a valid CSR ([https://datatracker.ietf.org/doc/html/rfc5967)] previously generated and submit it

**So that**

the CSR is used to generate the credentials to join the dataspace

*Acceptance Criteria:*\
# Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding an applicant dataspace participant, when I navigate to the approved onboarding request summary page, I should see a field to upload or input a valid CSR (Certificate Signing Request) in accordance with RFC 5967.\
# Given that I am uploading or inputting a CSR, when I submit the CSR, the system should validate the CSR against the RFC 5967 standard.\
# Given that I have uploaded or inputted a valid CSR, when I submit the CSR, the system should use the CSR to generate the credentials to join the dataspace.\
# Given that I upload or input an invalid CSR (e.g., malformed, incomplete, or non-compliant with RFC 5967), when I submit the CSR, the system should display an error message indicating that the CSR is invalid and prevent the generation of credentials.\
# Given that I upload or input a valid CSR, when the system validates it, I should see a confirmation message indicating that the CSR has been successfully validated.
