<!--
key: SIMPL-15662
type: Story
summary: "[UI] Participant filters credentials bound to a keypair"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-07-15
updated: 2026-12-01
-->

# SIMPL-15662 - [UI] Participant filters credentials bound to a keypair

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-15662 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the keypair detail view in the participant agent settings page

**I want to**

filter the list of credentials bound to the selected keypair by status, issuance date, and expiration date

**So that**

I can narrow down the credential list and focus on specific timeframes or lifecycle states

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the ONBOARDER_M role\
    **WHEN** I access the keypair detail page\
    **THEN** the "Credentials" section displays a filter area above the credentials table, which includes:
    1. a dropdown for filtering by status (VALID, EXPIRED, REVOKED, SUSPENDED)
    2. two input fields for specifying an issuance date range (start and end timestamps)
    3. two input fields for specifying an expiration date range (start and end timestamps)
2. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I select one or more values in the filters\
    **WHEN** I click the "Apply" button\
    **THEN** the system filters the credentials list according to the selected status and date ranges\
    **AND** the filtered results are displayed with updated pagination
3. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** one or more filters are applied\
    **WHEN** I navigate to the next or previous page of results\
    **THEN** the current filters remain active and affect the paginated results accordingly
4. **GIVEN** that filters are currently active\
    **WHEN** I clear the filter values and apply the changes\
    **THEN** the credentials table is refreshed to show the full unfiltered list
5. **GIVEN** that I am a user with the ONBOARDER_M role\
    **AND** I have applied one or more filters in the "Credentials" section on the keypair detail page\
    **AND** no credentials match the selected filter criteria\
    **WHEN** the filtered results are returned\
    **THEN** the credentials table is displayed with no rows

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

