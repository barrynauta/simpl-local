<!--
key: SIMPL-5594
type: Story
summary: "[UI] Dataspace participant downloads credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2257]
created: 2024-10-02
updated: 2026-12-01
-->

# SIMPL-5594 - [UI] Dataspace participant downloads credentials

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-5594 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site (APPLICANT), navigating to the onboarding request summary page, after submitting a CSR for my approved onboarding request

**I want to**

download the credentials from the summary page

**So that**

I can update the credentials in my agent

**Acceptance Criteria:**

1. **Given that the user is logged in to the Public Dataspace Onboarding Site and navigating the onboarding request summary page, when the onboarding request is approved, the Certificate Signing Request (CSR) has been uploaded and the participant's credentials have been renewed, then the page displays a "Download Credentials" button, allowing the user to download the credential**
2. **Given that the onboarding request is approved, and the participant's credentials have been renewed, when the user clicks the "Download Credentials" button, then the latest renewed credential is downloaded.**
3. **Given that the onboarding request is either pending or rejected, or the CSR has not been uploaded, then the "Download Credentials" button is not displayed on the onboarding request summary page.**
4. **Given that the user clicks the "Download Credentials" button, when the system successfully retrieves the credential, then the credential file is downloaded, and a success message is displayed to the user.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

