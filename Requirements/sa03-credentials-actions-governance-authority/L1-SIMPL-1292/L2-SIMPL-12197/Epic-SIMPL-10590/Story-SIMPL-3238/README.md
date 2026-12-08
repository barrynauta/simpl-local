<!--
key: SIMPL-3238
type: Story
summary: "[UI] Participant detail page - identity attributes ordering"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-10590]
created: 2024-07-31
updated: 2026-12-01
-->

# SIMPL-3238 - [UI] Participant detail page - identity attributes ordering

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-12197](../../README.md) (L2) › [SIMPL-10590](../README.md) (Epic) › SIMPL-3238 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* \_\_ role in the Dataspace Governance Authority, in the Participants Management page, viewing a participant detail information page, interacting with the Identity Attributes table list

**I want to**

select the list sort order by "Name", "Code" or "Last update date" columns in ascending/descending direction

**So that**

I view an ordered paginated list of Identity Attributes based on the selected filter

**Acceptance Criteria:**

1. **Given that I am a user logged in with the IATTR_M role in the Dataspace Governance Authority, when I access the participant detail information page and view the Identity Attributes table list, I should see options to select the sort order by "Name", "Code", or "Last update date" columns in ascending or descending direction.**
2. **Given that I have selected "Name" as the sort criterion, when I choose the ascending direction, the Identity Attributes table list should be sorted in alphabetical order by Name in ascending order.**
3. **Given that I have selected "Name" as the sort criterion, when I choose the descending direction, the Identity Attributes table list should be sorted in alphabetical order by Name in descending order.**
4. **Given that I have selected "Code" as the sort criterion, when I choose the ascending direction, the Identity Attributes table list should be sorted in alphabetical order by Code in ascending order.**
5. **Given that I have selected "Code" as the sort criterion, when I choose the descending direction, the Identity Attributes table list should be sorted in alphabetical order by Code in descending order.**
6. **Given that I have selected "Last update date" as the sort criterion, when I choose the ascending direction, the Identity Attributes table list should be sorted in chronological order by Last update date in ascending order.**
7. **Given that I have selected "Last update date" as the sort criterion, when I choose the descending direction, the Identity Attributes table list should be sorted in reverse chronological order by Last update date in descending order.**
8. **Given that I have sorted the Identity Attributes table list based on the selected column and direction, when I navigate through the paginated list, the sorting order should be maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed Identity Attributes.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10590 - Governance Authority assigns identity attributes to participants](../README.md) (Epic)

