<!--
key: SIMPL-13084
type: Story
summary: "[UI] Participant ordering the keypair list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-05-09
updated: 2026-12-01
-->

# SIMPL-13084 - [UI] Participant ordering the keypair list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-13084 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

participant user with the *Tier 2 setup administration (ONBOARDER_M)* role, on the participant agent settings page

**I want**

to sort the keypair list by the "Creation date" column in ascending or descending order

**So that**

I can more easily identify the oldest or most recently added key material for management actions

**Acceptance Criteria:**

1. **GIVEN** that I am a user logged in with the ONBOARDER_M role\
    **WHEN** I access the participant agent settings page\
    **THEN** I should see the keypair table with an option to sort by the "Creation date" column in ascending or descending order
2. **GIVEN** that I have selected the "Creation date" as the sort criterion\
    **WHEN** I choose the ascending direction\
    **THEN** the keypair list should be sorted chronologically by creation date from oldest to newest
3. **GIVEN** that I have selected the "Creation date" as the sort criterion\
    **WHEN** I choose the descending direction\
    **THEN** the keypair list should be sorted in reverse chronological order from newest to oldest
4. **GIVEN** that I have sorted the keypair table by "Creation date"\
    **WHEN** I navigate through the paginated list\
    **THEN** the selected sort order should be consistently applied across all pages

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

