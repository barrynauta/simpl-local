<!--
key: SIMPL-4511
type: Story
summary: "[UI] Agent roles information page - ordering"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19575]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4511 - [UI] Agent roles information page - ordering

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19575](../README.md) (Epic) › SIMPL-4511 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, in the Roles information page, viewing the roles table list

**I want to**

select the list sort order by "Name" or "Description" columns in ascending/descending direction

**So that**

I view an ordered paginated list of roles on the selected filter

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant's agent, when the user views the Roles information page and views the roles table list, then options to select the sort order by "Name" or "Description" columns in ascending or descending direction are displayed.**
2. **Given that the user has selected "Name" as the sort criterion, when the user chooses the ascending direction, then the roles table list is sorted in alphabetical order by Name in ascending order.**
3. **Given that the user has selected "Description" as the sort criterion, when the user chooses the ascending direction, then the roles table list is sorted in alphabetical order by Description in ascending order.**
4. **Given that the user has selected "Name" as the sort criterion, when the user chooses the descending direction, then the roles table list is sorted in alphabetical order by Name in descending order.**
5. **Given that the user has selected "Description" as the sort criterion, when the user chooses the descending direction, then the roles table list is sorted in alphabetical order by Description in descending order.**
6. **Given that the user has sorted the roles table list based on the selected column and direction, when the user navigates through the paginated list, then the sorting order is maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed roles.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19575 - Dataspace Participant - Roles management](../README.md) (Epic)

