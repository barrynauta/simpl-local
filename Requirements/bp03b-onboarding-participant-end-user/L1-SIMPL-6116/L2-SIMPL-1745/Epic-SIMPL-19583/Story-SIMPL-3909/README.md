<!--
key: SIMPL-3909
type: Story
summary: "[UI] Identity Attributes local copy information page"
status: Ready for DG Acceptance
priority: Medium
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19583]
created: 2024-08-26
updated: 2026-12-01
-->

# SIMPL-3909 - [UI] Identity Attributes local copy information page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-3909 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, viewing the Identity Attribute local copy information page

**I want to**

see a table list of identity attributes contained in the local copy with these headings:

- Name;
- Code;
- Assignable to roles (boolean value true if the Identity Attribute can be assigned to a participant's local role);
- Last update date;

**So that**

I view the paginated list of identity attributes assigned to the specified participant, which are contained in the local copy.

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page, then the page displays a table list of identity attributes with the correct column headings: "Name", "Code", "Assignable to roles", and "Last update date".**
2. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page and there are identity attributes assigned to the specified participant, then the table displays a paginated list of identity attributes with their corresponding values for "Name", "Code", "Assignable to roles", and "Last update date".**
3. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page, then the "Assignable to roles" column displays a boolean value (true or false) indicating whether the identity attribute can be assigned to a participant's local role.**
4. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page, then the table displays a pagination control that allows the user to navigate through the list of identity attributes assigned to the specified participant.**
5. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page, then the table displays a consistent and readable format for dates in the "Last update date" columns.**
6. **Given that the user is logged in without the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page, then the user is redirected to a 401 landing page stating that the resource is unavailable.**
7. **Given that the user is not logged in the participant, when the user navigates to the Identity Attribute local copy information page, then the user is redirected to the keycloak login page.**
8. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Identity Attribute local copy information page and there are no Identity Attributes stored locally, then the page displays an empty table list with the column headings: "Name", "Code", "Assignable to roles", and "Last update date".**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

