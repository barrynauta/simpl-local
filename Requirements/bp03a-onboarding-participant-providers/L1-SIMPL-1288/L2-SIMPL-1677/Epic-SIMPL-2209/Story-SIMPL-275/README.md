<!--
key: SIMPL-275
type: Story
summary: "[UI] Onboarding administration dashboard for NOTARY role – requests ordering"
status: Ready for DG Acceptance
priority: High
release: [Minor Release Q3-2024]
parents: [SIMPL-2209]
created: 2024-04-30
updated: 2026-12-01
-->

# SIMPL-275 - [UI] Onboarding administration dashboard for NOTARY role – requests ordering

> **Trace:** [BP03A · SIMPL-10765](../../../../README.md) (L0) › [SIMPL-1288](../../../README.md) (L1) › [SIMPL-1677](../../README.md) (L2) › [SIMPL-2209](../README.md) (Epic) › SIMPL-275 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As A**

dataspace governance authority user with the NOTARY role, in the onboarding administration dashboard, viewing the onboarding requests table list

**I want to**

select the list sort order by "request date" or "last update date" columns in ascending/descending direction

**So that**

I view an ordered paginated list of onboarding request based upon the selected filter

**Linked Sovereign X US ID:** ARU_US_031

**Acceptance Criteria:**

1. **Given that I am a dataspace governance authority user with the NOTARY role, when I access the onboarding administration dashboard and view the onboarding requests table list, I should see options to select the sort order by "request date" or "last update date" columns.**
2. **Given that I have selected the "request date" or "last update date" as the sort criterion, when I choose the ascending direction, the onboarding requests table list should be sorted in ascending order based on the selected date column.**
3. **Given that I have selected the "request date" or "last update date" as the sort criterion, when I choose the descending direction, the onboarding requests table list should be sorted in descending order based on the selected date column.**
4. **Given that I have sorted the onboarding requests table list based on the selected date column and direction, when I navigate through the paginated list, the sorting order should be maintained consistently across all pages, ensuring that the selected sort criterion applies uniformly to all displayed requests.**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2209 - Approving onboarding request procedure - UI](../README.md) (Epic)

