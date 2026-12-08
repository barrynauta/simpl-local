<!--
key: SIMPL-22408
type: Story
summary: "[UI][IMPROVEMENT] Dataspace participant downloads credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-2257]
created: 2025-12-15
updated: 2026-12-01
-->

# SIMPL-22408 - [UI][IMPROVEMENT] Dataspace participant downloads credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-22408 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*The goal of this improvement is to ensure that, once a credential has been issued and associated with an onboarding request, the applicant can download the same credential multiple times without triggering the issuance of additional credentials.*

**As a**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page after submitting a CSR for my approved onboarding request

**I want to**

download the credentials from the summary page

**So that**

I can update the credentials in my agent

**Acceptance Criteria:**

1. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** the onboarding request is approved\
    **AND** a CSR has been uploaded\
    **WHEN** I navigate to the onboarding request summary page\
    **THEN** the page displays a “Download Credentials” button**.**
2. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** the onboarding request is approved\
    **AND** no credential is associated with the onboarding request\
    **AND** I am viewing the onboarding request summary page\
    **WHEN** I click the “Download Credentials” button\
    **THEN** the page invokes POST /tier1/v2/participants/{participantId}/credentials to issue a new credential\
    **AND** the returned credentialId is stored on the onboarding request via PATCH /v1/onboardingRequests/{onboardingRequestId}.
3. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** the onboarding request summary page is displayed\
    **AND** a credential is already associated with the onboarding request\
    **WHEN** I click the “Download Credentials” button\
    **THEN** the page invokes GET /credentials/{credentialId}\
    **AND** the credential content is retrieved using the stored identifier.
4. **GIVEN** that I have clicked the “Download Credentials” button\
    **AND** the credential content is successfully retrieved via GET /credentials/{credentialId}\
    **WHEN** the download is initiated by the browser\
    **THEN** the browser downloads the credential file 'certificate.pem'\
    **AND** a success message is displayed to the user.
5. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** the onboarding request is pending or rejected, OR the CSR has not been uploaded\
    **WHEN** I navigate to the onboarding request summary page\
    **THEN** the “Download Credentials” button is not displayed.
6. **GIVEN** that I am logged in to the Public Dataspace Onboarding Site as an APPLICANT user\
    **AND** I am viewing the onboarding request summary page\
    **WHEN** I click the “Download Credentials” button\
    **AND** any backend operation fails (credential issuance, onboarding request update, or credential retrieval)\
    **THEN** an error message is displayed to the user\
    **AND** no credential file is downloaded.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

