<!--
key: SIMPL-3905
type: Story
summary: "[UI] Participant detail page - Assign attributes"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-10590]
created: 2024-08-26
updated: 2026-12-01
-->

# SIMPL-3905 - [UI] Participant detail page - Assign attributes

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-12197](../../README.md) (L2) › [SIMPL-10590](../README.md) (Epic) › SIMPL-3905 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority, in the Participants Management page, viewing a participant detail information page

**I want to**

add Identity Attributes to the participant

**So that**

I can manage the assignment between Identity Attributes and participant

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then the system displays an "Add" button.**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user clicks the "Add" button and filters for an Identity Attribute, then the system allows the user to select the desired Identity Attribute from the filter results.**
3. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user selects an Identity Attribute from the filter results and clicks the "Add" button, then the system adds the selected Identity Attribute to the list of assigned Identity Attributes for the selected Participant.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10590 - Governance Authority assigns identity attributes to participants](../README.md) (Epic)

