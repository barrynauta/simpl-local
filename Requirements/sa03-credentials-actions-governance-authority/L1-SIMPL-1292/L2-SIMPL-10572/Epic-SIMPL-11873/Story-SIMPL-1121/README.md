<!--
key: SIMPL-1121
type: Story
summary: "[UI] Governance Authority orders participants list"
status: Ready for DG Acceptance
priority: Medium
release: [Minor Release Q3-2024]
parents: [SIMPL-11873]
created: 2024-06-26
updated: 2026-12-01
-->

# SIMPL-1121 - [UI] Governance Authority orders participants list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-1121 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

user with *Tier 2 identity attributes manager* role in the Dataspace Governance Authority, in the Participants Management page, viewing the onboarded participants table list

**I want to**

select the list sort order by "Participant Type" or "Onboarding date" columns in ascending/descending direction

**So that**

I view an ordered paginated list of participants based on the selected filter

**Acceptance Criteria:**

1. **Given that I am a user logged in with IATTR_M role in the Dataspace Governance Authority, when I access the Participants Management page and view the onboarded participants table list, I should see options to select the sort order by "Participant Type" or "Onboarding date" columns in ascending or descending direction.**
2. **Given that I have selected "Participant Type" as the sort criterion, when I choose the ascending direction, the onboarded participants table list should be sorted in alphabetical order by Participant Type in ascending order.**
3. **Given that I have selected "Participant Type" as the sort criterion, when I choose the descending direction, the onboarded participants table list should be sorted in reverse alphabetical order by Participant Type in descending order.**
4. **Given that I have selected "Onboarding date" as the sort criterion, when I choose the ascending direction, the onboarded participants table list should be sorted in chronological order by Onboarding date in ascending order.**
5. **Given that I have selected "Onboarding date" as the sort criterion, when I choose the descending direction, the onboarded participants table list should be sorted in reverse chronological order by Onboarding date in descending order.**
6. **Given that I have sorted the onboarded participants table list based on the selected column and direction, when I navigate through the paginated list, the sorting order should be maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed participants.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

