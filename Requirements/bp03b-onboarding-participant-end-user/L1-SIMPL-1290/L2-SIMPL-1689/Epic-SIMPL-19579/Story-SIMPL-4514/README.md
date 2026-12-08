<!--
key: SIMPL-4514
type: Story
summary: "[UI] Agent users information page - ordering"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19579]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4514 - [UI] Agent users information page - ordering

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-1290](../../../README.md) (L1) › [SIMPL-1689](../../README.md) (L2) › [SIMPL-19579](../README.md) (Epic) › SIMPL-4514 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, in the users information page, viewing the users table list

**I want to**

select the list sort order by "Email" or "Username" columns in ascending/descending direction

**So that**

I view an ordered paginated list of users based on the selected filter

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant, when the user views the users information page and views the users table list, then options to select the sort order by "Email" or "Username" columns in ascending or descending direction are displayed.**
2. **Given that the user has selected "Email" as the sort criterion, when the user chooses the ascending direction, then the users table list is sorted in alphabetical order by Email in ascending order.**
3. **Given that the user has selected "Email" as the sort criterion, when the user chooses the descending direction, then the users table list is sorted in alphabetical order by Email in descending order.**
4. **Given that the user has selected "Username" as the sort criterion, when the user chooses the ascending direction, then the users table list is sorted in alphabetical order by Username in ascending order.**
5. **Given that the user has selected "Username" as the sort criterion, when the user chooses the descending direction, then the users table list is sorted in alphabetical order by Username in descending order.**
6. **Given that the user has sorted the users table list based on the selected column and direction, when the user navigates through the paginated list, then the sorting order is maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed users.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19579 - End users management](../README.md) (Epic)

