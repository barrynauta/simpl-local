<!--
key: SIMPL-5590
type: Story
summary: "[UI] Dataspace Governance Authority - revoking the participant access to dataspace"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10592]
created: 2024-10-02
updated: 2026-12-01
-->

# SIMPL-5590 - [UI] Dataspace Governance Authority - revoking the participant access to dataspace

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-10592](../README.md) (Epic) › SIMPL-5590 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager (IATTR_M)* \_\_ role in the Dataspace Governance Authority, on the Participants Management page, viewing the onboarded participants table list

**I want to**

be able to revoke the access of a selected dataspace participant from the table list

**So that**

the selected participant is blocked and no longer can interact with the other dataspace participants

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority and is viewing the onboarded participants table list in the Participants Management page, when the user selects a participant from the table list and clicks on the "Revoke Access" button, then the API request to revoke the participant's credential is sent with the correct participant Identifier parameter and the participant's credential is deleted, then a success message is displayed to the user and the participant is removed from the table list making no longer visible to the user.**
2. **Given that the user is logged in without the IATTR_M role in the Dataspace Governance Authority trying to access the page, then I'm going to be redirected to a 401 Landing Page because I do not have the necessary permissions to perform the action.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10592 - Dataspace Governance Authority - Actions on participant's credentials](../README.md) (Epic)

