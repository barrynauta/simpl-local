<!--
key: SIMPL-3904
type: Story
summary: "[UI] Participant detail page - Remove attributes"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10590]
created: 2024-08-26
updated: 2026-12-01
-->

# SIMPL-3904 - [UI] Participant detail page - Remove attributes

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-12197](../../README.md) (L2) › [SIMPL-10590](../README.md) (Epic) › SIMPL-3904 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* \_\_ role in the Dataspace Governance Authority, in the Participants Management page, viewing a participant detail information page

**I want to**

have, for each row in the Identity Attributes table list, a button to delete the Identity Attribute

**So that**

the Identity Attribute is no longer assigned to the participant

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then each row in the Identity Attributes table list displays a "Delete" button.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clicks on the "Delete" button for an Identity Attribute, then a confirmation dialog is displayed, asking the user to confirm the removal of the Identity Attribute.**
3. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user confirms the removal of an Identity Attribute, then the system removes the Identity Attribute from the list and updates the table list accordingly.**
4. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user cancels the removal of an Identity Attribute from the confirmation dialog, then the system does not remove the Identity Attribute and the table list remains unchanged.**
5. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the system removes an Identity Attribute, then a success message is displayed indicating that the Identity Attribute was removed successfully.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10590 - Governance Authority assigns identity attributes to participants](../README.md) (Epic)

