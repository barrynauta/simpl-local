<!--
key: SIMPL-14579
type: Story
summary: "[UI] Dataspace Governance Authority filters participant credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14579 - [UI] Dataspace Governance Authority filters participant credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14579 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 identity attributes manager (IATTR_M) role, on the Participant Detail Page, in the "Credentials" section in the Dataspace Governance Authority agent

**I want to**

filter the list of credentials issued to the selected participant by status, issuance date, and expiry date

**So that**

I can narrow the list and focus on specific credential subsets

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access the participant detail page\
    **THEN** the "Credentials" section displays a filter area above the credentials table, which includes:
    1. a dropdown for filtering by status (VALID, EXPIRED, REVOKED, SUSPENDED)
    2. two input fields for specifying an issuance date range (start and end timestamps)
    3. two input fields for specifying an expiry date range (start and end timestamps)
2. **GIVEN** that I am a user with the IATTR_M role\
    **AND** I select one or more values in the filters\
    **WHEN** I click the "Apply" button\
    **THEN** the system filters the credentials list according to the selected status and date ranges\
    **AND** the filtered results are displayed with updated pagination
3. **GIVEN** that I am a user with the IATTR_M role\
    **AND** one or more filters are applied\
    **WHEN** I navigate to the next or previous page of results\
    **THEN** the current filters remain active and affect the paginated results accordingly
4. **GIVEN** that filters are currently active\
    **WHEN** I clear the filter values and apply the changes\
    **THEN** the credentials table is refreshed to show the full unfiltered list

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

