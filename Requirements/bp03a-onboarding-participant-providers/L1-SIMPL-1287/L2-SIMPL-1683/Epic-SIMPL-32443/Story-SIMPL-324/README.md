<!--
key: SIMPL-324
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role – initialize the credentials creation"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-32443]
created: 2024-05-07
updated: 2026-12-01
-->

# SIMPL-324 - [UI] Onboarding administration dashboard for NOTARY role – initialize the credentials creation

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1683](../../README.md) (L2) › [SIMPL-32443](../README.md) (Epic) › SIMPL-324 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard, viewing a specific onboarding request information page and after clicking on the approve button

**I want**

the credentials of the approved applicant to be created, encoding the participant type in the credentials, and I want to be notified of the successful creation

**So that**

the credentials are available on the onboarding request status summary page to the onboarded dataspace participant responsible for onboarding

**Linked Sovereign X US ID:** ARU_US_074

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I click the "approve" button on the onboarding request information page, the system initiates the creation of credentials for the onboarded participant.**
2. **The credential creation process takes into account the participant type of the onboarded participant and encodes it into the credentials.**
3. **The system generates a unique set of credentials for each onboarded participant, and these credentials are stored and made available to the onboarded dataspace participant responsible for onboarding.**
4. **The system provides a confirmation or success message to the dataspace governance authority user with the NOTARY role, indicating that the credential creation process has been completed successfully, and the credentials are available for the onboarded participant.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-32443 - Governance Authority issues credentials to approved data space participant](../README.md) (Epic)

