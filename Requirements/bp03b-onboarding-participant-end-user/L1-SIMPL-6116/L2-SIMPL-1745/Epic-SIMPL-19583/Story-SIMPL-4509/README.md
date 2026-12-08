<!--
key: SIMPL-4509
type: Story
summary: "[UI] Identity Attributes local copy information page - ordering"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-19583]
created: 2024-09-10
updated: 2026-12-01
-->

# SIMPL-4509 - [UI] Identity Attributes local copy information page - ordering

> **Trace:** [BP03B · SIMPL-10766](../../../../README.md) (L0) › [SIMPL-6116](../../../README.md) (L1) › [SIMPL-1745](../../README.md) (L2) › [SIMPL-19583](../README.md) (Epic) › SIMPL-4509 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 1 user and role manager* role in a dataspace participant, in the Identity Attribute local copy information page, viewing the local identity attributes table list

**I want to**

select the list sort order by "Name", "Code" or "Last update date" columns in ascending/descending direction

**So that**

I view an ordered paginated list of Identity Attributes based on the selected filter

**Acceptance Criteria:**

1. **Given that the user is logged in with the T1UAR_M role in the participant, when the user accesses the Identity Attribute local copy information page and views the local identity attributes table list, then options to select the sort order by "Name", "Code", or "Last update date" columns in ascending or descending direction are displayed.**
2. **Given that the user has selected "Name" as the sort criterion, when the user chooses the ascending or descending direction, then the local identity attributes table list is sorted in alphabetical order by Name in ascending or descending order.**
3. **Given that the user has selected "Code" as the sort criterion, when the user chooses the ascending or descending direction, then the local identity attributes table list is sorted in alphabetical order by Code in ascending or descending order.**
4. **Given that the user has selected "Last update date" as the sort criterion, when the user chooses the ascending or descending direction, then the local identity attributes table list is sorted in chronological or reverse chronological order by Last update date in descending order.**
5. **Given that the user has sorted the local identity attributes table list based on the selected column and direction, when the user navigates through the paginated list, then the sorting order is maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed Identity Attributes.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-19583 - Dataspace Participant - Identity attributes assignment to roles](../README.md) (Epic)

