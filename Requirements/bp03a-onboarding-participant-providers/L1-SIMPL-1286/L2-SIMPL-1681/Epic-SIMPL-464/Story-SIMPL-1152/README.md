<!--
key: SIMPL-1152
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant"
status: Ready for DG Acceptance
priority: Medium
impact_on: Business
release: [Minor Release Q3-2024]
parents: [SIMPL-464]
created: 2024-06-28
updated: 2026-12-01
-->

# SIMPL-1152 - [UI] Onboarding administration dashboard for NOTARY role - selecting Identity Attributes for applicant partipant

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1286](../../../README.md) (L1) › [SIMPL-1681](../../README.md) (L2) › [SIMPL-464](../README.md) (Epic) › SIMPL-1152 (Story)
>
> **Story** · 🟢 **Developed** · Impact on: **Business**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the *Tier 2 authorization operator* role, in the onboarding administration dashboard, viewing the paginated table list of Identity Attributes available to be distributed to the applicant participant with all selected Identity Attributes

**I want to**

unselect a subset of the shown item

**So that**

I decide what are the ABAC permissions for the applicant participant

**Acceptance Criteria:**

1. **Given that the user is logged in with the NOTARY role, and is viewing the paginated table list of Identity Attributes available to be distributed to the applicant participant, when the user unselects a subset of the shown Identity Attributes, then the system updates the selection status of the unselected Identity Attributes to "not selected".**
2. **Given that the user unselects a subset of the shown Identity Attributes, then the system updates the display of the selected Identity Attributes to reflect the changes, and ensures that only the selected Identity Attributes are displayed as "selected" to the applicant participant.**
3. **Given that the user unselects o select back a subset of the shown Identity Attributes, and clicks on "Approve" button, then the system assign the selected Identity Attributes to the applicant participant**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-464 - Dataspace governance authority selects attributes for onboarded participant](../README.md) (Epic)

