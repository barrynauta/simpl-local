<!--
key: SIMPL-10533
type: Story
summary: "[UI] Dataspace Governance Authority - participants management page - suspending or reactivating the participant credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-10592]
created: 2025-02-18
updated: 2026-12-01
-->

# SIMPL-10533 - [UI] Dataspace Governance Authority - participants management page - suspending or reactivating the participant credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-10533 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This user story is implementing the UI functionality of suspending/reactivating the participant's credentials as described in IAA - Credentials actions by the Governance Authority - SIMPL - Confluence*

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* role in the Dataspace Governance Authority, on the Participants Management page, viewing the onboarded participants table list

**I want to**

be able to suspend/reactivate the access of a selected dataspace participant from the table list

**So that**

the selected participant is temporarily blocked/unblocked and cannot interact/can interact again with the other dataspace participants

**Acceptance Criteria:**

- **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and is viewing the onboarded participants table list on the Participants Management page, when the user selects a participant from the table list and clicks on the "Suspend Credentials" button, then the participant remains visible in the table list with the status updated to "Suspended".**
- **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and is viewing the onboarded participants table list, when a participant has a "Suspended" status, then the "Suspend Credentials" button is replaced with a "Reactivate Credentials" button, allowing the IATTR_M to restore the participant's credential.**
- **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and is viewing the onboarded participants table list, when the user selects a participant with "Suspended" status and clicks on the "Reactivate Credentials" button, then the participant's status is updated to "Active" while remaining visible in the table list.**
- **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and a participant's credential is in the "Revoked" status, then the "Suspend Credentials" and "Reactivate Credentials" buttons are not visible, ensuring that a revoked credential cannot be suspended or reactivated.**
- **Given that the user is logged in without the IATTR_M role in the Dataspace Governance Authority and tries to access the Participants Management page, then the system should redirect them to a 401 Landing Page, preventing unauthorized access.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

