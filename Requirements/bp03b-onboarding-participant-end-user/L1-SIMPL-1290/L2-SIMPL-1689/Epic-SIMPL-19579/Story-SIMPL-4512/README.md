<!--
key: SIMPL-4512
type: Story
summary: "[UI] Agent users information page"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19579]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4512 - [UI] Agent users information page

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-4512 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, viewing the users information page

**I want to**

see a table list of participants users with these headings:

- Email;
- First Name;
- Last Name;
- Username;

**So that**

I view the paginated list of users of the specified participant.

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Agent users information page, then the page displays a table list of users with the correct column headings: "Email", "First Name", "Last Name", and "Username".**
2. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Agent users information page and there are users associated with the specified participant, then the table displays a paginated list of users with their corresponding values for "Email", "First Name", "Last Name", and "Username".**
3. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Agent users information page, then the table displays a pagination control that allows the user to navigate through the list of users associated with the specified participant.**
4. **Given that the user is logged in without the T1UAR_M role in the participant, when the user navigates to the Agent users information page, then the user is redirected to a 401 landing page stating that the resource is unavailable.**
5. **Given that the user is not logged in to the participant, when the user navigates to the Agent users information page, then the user is redirected to the keycloak login page.**
6. **Given that the user is logged in with the T1UAR_M role in the participant, when the user navigates to the Agent users information page and there are no users associated with the specified participant, then the page displays an empty table list with the column headings: "Email", "First Name", "Last Name", and "Username".**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

