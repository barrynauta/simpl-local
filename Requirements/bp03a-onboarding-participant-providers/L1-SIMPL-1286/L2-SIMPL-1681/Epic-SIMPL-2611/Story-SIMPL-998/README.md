<!--
key: SIMPL-998
type: Story
summary: "[UI] Manage the assignment of Identity Attributes to a dataspace participant type"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-2611]
created: 2024-06-18
updated: 2026-12-01
-->

# SIMPL-998 - [UI] Manage the assignment of Identity Attributes to a dataspace participant type

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1286](../../../README.md) (L1) › [SIMPL-1681](../../README.md) (L2) › [SIMPL-2611](../README.md) (Epic) › SIMPL-998 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority, in a dataspace participant type detail page

**I want to**

add/remove any Identity Attributes from the list of the assigned Identity Attributes

**So that**

I can change the assignment between Identity Attributes and Participant types

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user views the participant type detail page, then the system displays the correct list of Identity Attributes assigned to the selected Participant Type.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clicks the "Add" button and filters for an Identity Attribute, then the system allows the user to select the desired Identity Attribute from the filter results.**
3. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user selects an Identity Attribute from the filter results and clicks the "Add" button, then the system adds the selected Identity Attribute to the list of assigned Identity Attributes for the selected Participant Type.**
4. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clicks the "x" next to an assigned Identity Attribute, then the system ask the user if he want to remove the identity Attribute for the selected Participant Type.**
5. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clicks the "x" next to an assigned Identity Attribute and the user confirm the action, the system remove the identity Attribute for the selected Participant Type.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2611 - Managing identity attributes of participant types - UI](../README.md) (Epic)

