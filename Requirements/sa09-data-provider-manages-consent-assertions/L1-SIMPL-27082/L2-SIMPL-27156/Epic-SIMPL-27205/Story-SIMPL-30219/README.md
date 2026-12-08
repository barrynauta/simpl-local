<!--
key: SIMPL-30219
type: Story
summary: "[UI][IMPROVEMENT] Add creation date and update date to consent assertion list"
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27205]
created: 2026-07-15
updated: 2026-12-01
-->

# SIMPL-30219 - [UI][IMPROVEMENT] Add creation date and update date to consent assertion list

> **Trace:** [SA09 · SIMPL-26074](../../../../README.md) (L0) › [SIMPL-27082](../../../README.md) (L1) › [SIMPL-27156](../../README.md) (L2) › [SIMPL-27205](../README.md) (Epic) › SIMPL-30219 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Simpl-Open End User responsible with the Consent Manager (CONSENT_M) role, responsible for managing consent assertions

**I want to**

via UI, view the creation and update date of consent assertions in the list

**so that**

 I can quickly identify the most recently created or modified assertions and keep an accurate overview of consent activity

**Acceptance Criteria**

1. **GIVEN** that I am logged in with the CONSENT_M role\
    **AND** consent assertions have been created in the past\
    **WHEN** I open the page to list consent assertions\
    **THEN** the page displays a paginated table with these additional column headers Creation Timestamp and Last Update Timestamp\
    **AND** the columns shows the date and time of the creation or update of the assertion
2. **GIVEN** I am an authenticated user with CONSENT_M role  \
    **WHEN** I open the page to list consent assertions\
    **AND** I specify the sort criterion (Creation Date, Last Update Timestamp)\
    **THEN** the system sorts the consent assertions table to display items reflecting the sorting criterion (both ascending and descending).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27205 - Data Provider consults and updates consent assertions](../README.md) (Epic)

