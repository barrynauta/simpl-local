<!--
key: SIMPL-14542
type: Story
summary: "[UI][REFACTOR] Dataspace Governance Authority ordering the onboarded participants list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14542 - [UI][REFACTOR] Dataspace Governance Authority ordering the onboarded participants list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14542 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participant Management Page in the Dataspace Governance Authority agent

**I want to**

sort the participants list by the "Onboarding Date" column in ascending or descending order

**So that**

I can more easily identify the oldest or most recently onboarded participants

**Acceptance Criteria:**

1. **GIVEN** that I am a user logged in with the IATTR_M role\
    **WHEN** I access the Participant Management Page\
    **THEN** I should see the participants table with an option to sort by the "Onboarding Date" column in ascending or descending order
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I have selected the "Onboarding Date" as the sort criterion\
    **WHEN** I choose the ascending direction\
    **THEN** the participants list should be sorted chronologically by creationTimestamp from oldest to newest
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I have selected the "Onboarding Date" as the sort criterion\
    **WHEN** I choose the descending direction\
    **THEN** the participants list should be sorted in reverse chronological order from newest to oldest
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I have sorted the participants table by "Onboarding Date"\
    **WHEN** I navigate through the paginated list\
    **THEN** the selected sort order should be consistently applied across all pages
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I have sorted the participants table by "Organization Name"\
    **WHEN** I navigate through the paginated list\
    **THEN** the selected sort order should be consistently applied across all pages
6. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I have sorted the participants table by "Last Update Date"\
    **WHEN** I navigate through the paginated list\
    **THEN** the selected sort order should be consistently applied across all pages

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

