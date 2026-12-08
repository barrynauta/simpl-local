<!--
key: SIMPL-3237
type: Story
summary: "[UI] Participant detail page - identity attributes"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-10590]
created: 2024-07-31
updated: 2026-12-01
-->

# SIMPL-3237 - [UI] Participant detail page - identity attributes

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-12197](../../README.md) (L2) › [SIMPL-10590](../README.md) (Epic) › SIMPL-3237 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority, in the Participants Management page, viewing a participant detail information page

**I want to**

see a table list of identity attributes with these headings:

- Name;
- Code;
- Assignable to roles (boolean value true if the Identity Attribute can be assigned to a participant's local role);
- Enabled (boolean value true if the Identity Attribute is assignable to participants);
- Creation date;
- Last update date.

**So that**

I view the paginated list of identity attributes assigned to the specified participant

**Acceptance Criteria:**

1. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then the page displays a table list of identity attributes with the correct column headings: "Name", "Code", "Assignable to roles", "Enabled", "Creation date", and "Last update date".**
2. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page and there are identity attributes assigned to the specified participant, then the table displays a paginated list of identity attributes with their corresponding values for "Name", "Code", "Assignable to roles", "Enabled", "Creation date", and "Last update date".**
3. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then the "Assignable to roles" column displays a boolean value (true or false) indicating whether the identity attribute can be assigned to a participant's local role.**
4. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then the "Enabled" column displays a boolean value (true or false) indicating whether the identity attribute is assignable to participants.**
5. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then the table displays a pagination control that allows the user to navigate through the list of identity attributes assigned to the specified participant.**
6. **Given that the user is logged in with the IATTR_M role in the Dataspace Governance Authority, when the user navigates to the participant detail information page, then the table displays a consistent and readable format for dates in the "Creation date" and "Last update date" columns.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10590 - Governance Authority assigns identity attributes to participants](../README.md) (Epic)

