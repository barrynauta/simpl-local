<!--
key: SIMPL-17945
type: Story
summary: "[UI][REFACTOR] Dataspace participant downloads credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2257]
created: 2025-09-08
updated: 2026-12-01
-->

# SIMPL-17945 - [UI][REFACTOR] Dataspace participant downloads credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-17945 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story refactors the API endpoint called by the page functionality using the v2 endpoint*

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page after submitting a CSR for my approved onboarding request

**I want to**

download the credentials from the summary page

**So that**

I can update the credentials in my agent

**Acceptance Criteria:**

1. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** the onboarding request I followed is approved\
    **AND** the CSR has been uploaded\
    **WHEN** I navigate to the onboarding request summary page\
    **THEN** the page displays a "Download Credentials" button
2. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** that the onboarding request is approved\
    **WHEN** I click the "Download Credentials" button\
    **THEN** the page should invoke the POST tier1/v2/participants/{participantId}/credentials API to retrieve the credential\
    **AND** the credential is downloaded
3. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** that the onboarding request is either pending or rejected,\
    **OR** the CSR has not been uploaded\
    **WHEN** I view the onboarding request summary page\
    **THEN** the "Download Credentials" button is disabled
4. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** that I click the "Download Credentials" button\
    **WHEN** the system successfully retrieves the credential through the API call\
    **THEN** the credential file is downloaded\
    **AND** a success message is displayed to the user

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

