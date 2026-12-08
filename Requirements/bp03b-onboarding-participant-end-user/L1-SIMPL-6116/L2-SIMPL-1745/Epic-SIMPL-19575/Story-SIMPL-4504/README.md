<!--
key: SIMPL-4504
type: Story
summary: "[UI] Agent roles information page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19575]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4504 - [UI] Agent roles information page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-4504 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, viewing the Roles information page

**I want to**

see a table list of roles with these headings:

- Name
- Description (capped to 100 characters, then suspension points are displayed)

**So that**

I view the paginated list of roles defined by the participant's agent.

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user navigates to the Roles information page, then the page displays a table list of roles with the correct column headings: "Name" and "Description".**
2. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user navigates to the Roles information page and there are roles defined by the participant's agent, then the table displays a paginated list of roles with their corresponding values for "Name" and "Description".**
3. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user navigates to the Roles information page, then the table displays a pagination control that allows the user to navigate through the list of roles defined by the participant's agent.**
4. **Given that the user is logged in without the T1UAR_M role in the participant's agent, when the user navigates to the Roles information page, then the user is redirected to a 403 landing page stating that the resource is unavailable.**
5. **Given that the user is not logged in to the participant's agent, when the user navigates to the Roles information page, then the user is redirected to the keycloak login page.**
6. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user navigates to the Roles information page and there are no roles defined by the participant's agent, then the page displays an empty table list with the column headings: "Name" and "Description".**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

