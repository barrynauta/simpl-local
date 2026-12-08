<!--
key: SIMPL-14544
type: Story
summary: "[UI][REFACTOR] Dataspace Governance Authority filters the onboarded participants list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14544 - [UI][REFACTOR] Dataspace Governance Authority filters the onboarded participants list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14544 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participant Management Page in the Dataspace Governance Authority agent

**I want to**

filter the list of onboarded participants by onboarding date range or organization

**So that**

I can limit the list to a specific time window and focus on relevant participant entries

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I'm viewing the Participant Management Page\
    **THEN** a filter section is displayed above the participants' table, containing two input fields for "Onboarding Date range" (start and end date selection)
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I specify an "Onboarding Date range"\
    **WHEN** I click the "Apply" button\
    **THEN** the system filters the participants table to display only participants whose creation timestamp falls within the selected range
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I specify an "Organization"\
    **WHEN** I click the "Apply" button\
    **THEN** the system filters the participants table to display only participants whose organization contains the specified string (pattern matching search)
4. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that I applied the onboarding date filter\
    **WHEN** the system displays the filtered results\
    **THEN** the paginated list is updated accordingly\
    **AND** the pagination control reflects the filtered result set
5. **GIVEN** that I am a user with the IATTR_M role\
    **AND** that filters are currently active\
    **WHEN** I clear or modify the date range and reapply\
    **THEN** the participants' table is refreshed based on the new filter criteria

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

