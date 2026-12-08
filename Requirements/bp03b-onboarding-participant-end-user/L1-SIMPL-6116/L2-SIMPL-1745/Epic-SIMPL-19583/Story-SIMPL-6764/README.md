<!--
key: SIMPL-6764
type: Story
summary: "[UI] Agent role detail page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19583]
created: 2024-10-29
updated: 2026-12-01
-->

# SIMPL-6764 - [UI] Agent role detail page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-6764 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager (T1UAR_M)* role in a dataspace participant, in the Roles information page, viewing the roles table list

**I want to**

interact with one of the roles in the table list, by clicking on each section

**So that**

I view the detail page for the selected role

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant's agent when the user clicks on one of the roles on the roles table list, then the system navigates to the corresponding participant type detail page.**
2. **Given that the user is logged in with the T1UAR_M role in the participant's agent in the role detail page, then I will see the summary page containing the details for the roles ("Name" and "Description") and the modifiable list of identity attributes with the actual assigned attributes to the role.**
3. **Given that the user is logged in without the T1UAR_M role in the participant, when the user navigates to the Agent roles information page, then the user is redirected to a 401 landing page stating that the resource is unavailable.**
4. **Given that the user is not logged in to the participant, when the user navigates to the Agent roles information page, then the user is redirected to the keycloak login page.**\*\*

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

