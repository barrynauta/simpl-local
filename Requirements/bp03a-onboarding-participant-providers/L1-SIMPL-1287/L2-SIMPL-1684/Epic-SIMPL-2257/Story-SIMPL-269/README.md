<!--
key: SIMPL-269
type: Story
summary: "[UI] Applicant dataspace participant user with \"rejected\" onboarding request download credentials archive"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2257]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-269 - [UI] Applicant dataspace participant user with "rejected" onboarding request download credentials archive

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-269 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user, with any role, responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site, after a dataspace governance authority user with NOTARY role rejected the onboarding request

**I want to**

check that I am not able to download a credentials archive

**So that**

 I cannot progress with the onboarding procedure

**Linked Sovereign X US ID:** ARU_US_084

**Acceptance Criteria:**

1.  **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding with any role, and the onboarding request associated with my participant has been rejected by a dataspace governance authority user with NOTARY role, when I navigate to the onboarding request status summary page, I should not see any option or indication to download a credentials archive for the rejected request.**
2. **Given that I attempt to locate the option to download credentials archive for the rejected onboarding request, when I search through the request details and available actions on the status summary page, I should not find any such option presented to me.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

