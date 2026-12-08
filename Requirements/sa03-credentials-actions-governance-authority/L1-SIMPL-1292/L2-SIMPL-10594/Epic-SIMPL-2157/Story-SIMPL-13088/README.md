<!--
key: SIMPL-13088
type: Story
summary: "[UI] Participant agent filters the keypair list"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
components: [IAA]
parents: [SIMPL-2157]
created: 2025-05-09
updated: 2026-12-01
-->

# SIMPL-13088 - [UI] Participant agent filters the keypair list

> **Trace:** [SA03 · SIMPL-10778](../../../../README.md) (L0) › [SIMPL-1292](../../../README.md) (L1) › [SIMPL-10594](../../README.md) (L2) › [SIMPL-2157](../README.md) (Epic) › SIMPL-13088 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user with the Tier 2 setup administration (ONBOARDER_M) role, on the participant agent settings page

**I want**

to filter the list of keypairs on the active flag, providing a creation date range, or searching by name

**So that**

I can limit the list of displayed keypairs and focus on specific keypairs

**Acceptance Criteria:**

1. **GIVEN** that the user is logged in with the ONBOARDER_M role\
    **WHEN** the user is viewing the participant agent settings page\
    **THEN** a filter section is displayed to the left of the keypair table, containing:
    1. a checkbox for "Active" filter (boolean choice)
    2. two input fields for "Creation date range" (start and end dates choice)
    3. text input for filtering by "Name" (supports partial matching)
2. **GIVEN** that the user selects a value in the "Active" filter\
    **WHEN** the user clicks the "Apply" button\
    **THEN** the system filters the keypair table to display only the keypairs whose active status matches the selected value
3. **GIVEN** that the user specifies a "Creation date range"\
    **WHEN** the user clicks the "Apply" button\
    **THEN** the system filters the keypair table to display only the keypairs whose creation date falls within the selected range
4. **GIVEN** that the user enters text in the "Name" filter\
    **WHEN** the user clicks the "Apply" button\
    **THEN** the system filters the keypair table to display only keypairs whose name contains the entered text (case-insensitive partial match)
5. **GIVEN** that the user applies one or more filters (Active, Creation Date, Name)\
    **WHEN** the filters are applied\
    **THEN** the system updates the paginated list of keypairs to reflect the filtered results, and the pagination control is updated accordingly
6. **GIVEN** that filters are currently active\
    **WHEN** the user clears or modifies the filter values and re-applies\
    **THEN** the keypair table is refreshed based on the new filter criteria

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2157 - Participant - Installed credentials status](../README.md) (Epic)

