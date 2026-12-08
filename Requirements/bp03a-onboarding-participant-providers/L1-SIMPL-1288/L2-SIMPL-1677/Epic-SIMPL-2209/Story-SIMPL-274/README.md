<!--
key: SIMPL-274
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role – requests are present"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2209]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-274 - [UI] Onboarding administration dashboard for NOTARY role – requests are present

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2209](../README.md) (Epic) › SIMPL-274 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard

**I want to**

see the onboarding requests table list with this heading:

 - status (in progress/accepted/rejected);

 - requester email;

 - participant type;

 - request date.

**So that**

I view a paginated list of onboarding requests

**Linked Sovereign X US ID:** ARU_US_031

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard, I should see a table with the following headings: "Status", "Requester Email", "Participant Type", and "Request Date".**
2. **Given that the onboarding administration dashboard displays a list of onboarding requests, when there are requests present, the table should populate with relevant data for each request, including the status (in progress/accepted/rejected), requester email, participant type, and request date.**
3. **Given that the onboarding administration dashboard displays a list of onboarding requests, when I navigate to subsequent pages of the paginated list, if pagination is implemented, I should be able to view additional requests on each page, ensuring that all requests are accessible and manageable within the dashboard.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2209 - Approving onboarding request procedure - UI](../README.md) (Epic)

