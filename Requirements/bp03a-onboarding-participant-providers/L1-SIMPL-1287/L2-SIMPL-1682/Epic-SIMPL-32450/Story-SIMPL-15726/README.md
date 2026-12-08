<!--
key: SIMPL-15726
type: Story
summary: "[UI][IMPROVEMENT] Prevent Certificate Signing Request upload if credentials are already installed"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-32450]
created: 2025-07-16
updated: 2026-12-01
-->

# SIMPL-15726 - [UI][IMPROVEMENT] Prevent Certificate Signing Request upload if credentials are already installed

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1682](../../README.md) (L2) › [SIMPL-32450](../README.md) (Epic) › SIMPL-15726 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for onboarding an applicant dataspace participant (logged in as APPLICANT), navigating to the approved onboarding request summary page

**I want to**

be prevented from uploading a new Certificate Signing Request (CSR) if a credential has already been installed for the participant

**So that**

I avoid submitting a redundant CSR once onboarding is complete and credential management has moved to the Dataspace Governance Authority.

**Acceptance Criteria:**

1. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** the participant agent associated with my onboarding request has no installed credentials\
    **WHEN** I navigate to the approved onboarding request summary page\
    **THEN** I should see an interface to upload or input a Certificate Signing Request (CSR)\
    **AND** the CSR input area and upload button are enabled
2. **GIVEN** that I am logged in with the APPLICANT role\
    **AND** the participant agent associated with my onboarding request has already installed an active credential\
    **WHEN** I view the onboarding request summary page\
    **THEN** the CSR upload/input button is disabled\
    **AND** a message is displayed informing me that the credential is already installed

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32450 - Approved participant applicant submits credentials creation request](../README.md) (Epic)

