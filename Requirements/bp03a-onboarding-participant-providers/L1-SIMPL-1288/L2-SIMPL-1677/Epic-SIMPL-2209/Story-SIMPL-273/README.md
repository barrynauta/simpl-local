<!--
key: SIMPL-273
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role – no requests"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2209]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-273 - [UI] Onboarding administration dashboard for NOTARY role – no requests

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2209](../README.md) (Epic) › SIMPL-273 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard without any onboarding requests

**I want to**

see an empty table list with this heading:

 - status (in progress/accepted/rejected);

 - requester email;

 - participant type;

 - request date.

**So that**

I view an empty paginated list of onboarding requests

**Linked Sovereign X US ID:** ARU_US_031

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard, I should see a table with the following headings: "Status", "Requester Email", "Participant Type", and "Request Date".**
2. **Given that I am viewing the onboarding administration dashboard, when there are no onboarding requests present, the table should display a message indicating that there are no requests available, ensuring clarity for the user.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2209 - Approving onboarding request procedure - UI](../README.md) (Epic)

