<!--
key: SIMPL-268
type: Story
summary: "[UI] Applicant dataspace participant user with \"approved\" onboarding request download credentials archive"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2257]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-268 - [UI] Applicant dataspace participant user with "approved" onboarding request download credentials archive

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1287](../../../README.md) (L1) › [SIMPL-1684](../../README.md) (L2) › [SIMPL-2257](../README.md) (Epic) › SIMPL-268 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user responsible for onboarding an applicant dataspace participant logged in to the Public Dataspace Onboarding Site, after a dataspace goverance authority user with NOTARY role approved the onboarding request

**I want to**

download the credential archive from the onboarding request status summary page

**So that**

I'm able to install the credentials in my agent

**Linked Sovereign X US ID**: ARU_US_084

**Acceptance Criteria:**

1. **Given that I am logged in to the Public Dataspace Onboarding Site as a user responsible for onboarding, and the onboarding request associated with my participant has been approved by a dataspace governance authority user with NOTARY role, when I navigate to the onboarding request status summary page, I should see a button or link labeled "Download Credentials Archive" next to the approved request.**
2. **Given that I locate the "Download Credentials Archive" button/link associated with the approved onboarding request, when I click on it, a download should be initiated immediately, providing me with a compressed archive containing the necessary credentials.**
3. **Given that I have downloaded the credentials archive successfully, when I extract the contents of the archive, I should find all required credentials and related files.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2257 - The onboarded participant stores its credentials in its agent](../README.md) (Epic)

