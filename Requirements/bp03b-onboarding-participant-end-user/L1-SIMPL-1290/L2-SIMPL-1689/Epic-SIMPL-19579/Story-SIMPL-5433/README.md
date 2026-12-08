<!--
key: SIMPL-5433
type: Story
summary: "[UI][IMPROVEMENT] Agent users information page - displaying roles for each user"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19579]
created: 2024-09-30
updated: 2026-12-01
-->

# SIMPL-5433 - [UI][IMPROVEMENT] Agent users information page - displaying roles for each user

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-5433 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

*This story improves the story SIMPL-4512 adding the roles column into the table list*

**As A**

user with *Tier 1 user and role manager* role (T1UAR_M) in a dataspace participant, viewing the users information page

**I want to**

see the role's additional column

**So that**

I also view the roles of each user

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Agent users information page, then the page displays a table list of users with the correct column headings: "Email", "First Name", "Last Name", "Username", and "Roles".**
2. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Agent users information page and there are users associated with the specified participant, then the table displays a paginated list of users with their corresponding values for "Email", "First Name", "Last Name", "Username", and "Roles".**
3. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user navigates to the Agent users information page, then the table displays a pagination control that allows the user to navigate through the list of users associated with the specified participant.**
4. **Given that the user is logged in with the T1UAR_M role in a dataspace participant, when the user views the "Roles" column, then the column displays a list of roles assigned to each user, separated by commas or other appropriate separators.**
5. **Given that the user is logged in without the T1UAR_M role in the participant, when the user navigates to the Agent users information page, then the user is redirected to a 401 landing page stating that the resource is unavailable.**
6. **Given that the user is not logged in to the participant, when the user navigates to the Agent users information page, then the user is redirected to the keycloak login page.**
7. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Agent users information page and there are no users associated with the specified participant, then the page displays an empty table list with the column headings: "Email", "First Name", "Last Name", "Username", and "Roles".**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

