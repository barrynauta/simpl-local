<!--
key: SIMPL-14580
type: Story
summary: "[UI] Dataspace Governance Authority sorts participant credentials"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-11873]
created: 2025-06-23
updated: 2026-12-01
-->

# SIMPL-14580 - [UI] Dataspace Governance Authority sorts participant credentials

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10572](../../README.md) (L2) › [SIMPL-11873](../README.md) (Epic) › SIMPL-14580 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 identity attributes manager (IATTR_M) role, in the "Credentials" section on the Participant Detail Page in the Dataspace Governance Authority agent

**I want to**

sort the list of credentials issued to the selected participant by status, issuance date, or expiry date

**So that**

I can organize credentials based on their validity or issuance/expiration timeline

**Acceptance Criteria:**

1. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I access the participant detail page\
    **THEN** I see a "Credentials" table with sortable column headers for:
    1. Status,
    2. Issuance date,
    3. Expiry date
2. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I click on the "Status" column header\
    **THEN** the table is sorted by credential status in ascending or descending alphabetical order\
    **AND** the sort direction is visually indicated in the UI
3. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I click on the "Issuance date" column header\
    **THEN** the credentials are sorted chronologically by issuance date in ascending or descending order\
    **AND** the sort direction is visually indicated
4. **GIVEN** that I am a user with the IATTR_M role\
    **WHEN** I click on the "Expiry date" column header\
    **THEN** the credentials are sorted by expiration date in ascending or descending order\
    **AND** the sort direction is visually indicated
5. **GIVEN** that I have selected a sort criterion (status, issuance date, or expiry date)\
    **WHEN** I navigate between paginated pages\
    **THEN** the selected sort order is consistently applied across all pages of the credential list

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11873 - Dataspace Governance Authority - Credentials information on participants](../README.md) (Epic)

