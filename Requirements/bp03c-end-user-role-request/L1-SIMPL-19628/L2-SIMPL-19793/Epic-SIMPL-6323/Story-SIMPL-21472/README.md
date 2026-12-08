<!--
key: SIMPL-21472
type: Story
summary: "[UI] Participant Tier 1 User Roles manager views role requests"
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-6323]
created: 2025-11-27
updated: 2026-12-01
-->

# SIMPL-21472 - [UI] Participant Tier 1 User Roles manager views role requests

> **Trace:** [BP03C · SIMPL-19611](../../../../README.md) (L0) › [SIMPL-19628](../../../README.md) (L1) › [SIMPL-19793](../../README.md) (L2) › [SIMPL-6323](../README.md) (Epic) › SIMPL-21472 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Participant user with the Tier 1 user and role manager role (T1UAR_M) in the Role Request Management page

**I want to**

see a table list of role requests with these headings:

"ID",

"Status",

"Created By",

"Creation Date",

"Last Update Date",

"Actions"

**So that**

I have a clear overview of all role requests submitted for my Participant's Agents, which allows me to properly review the open role requests.

**Acceptance Criteria**

1. **GIVEN** I am an authenticated user with T1UAR_M role  \
    **WHEN** I view the Role Request Management page  \
    **THEN** the page displays a paginated table with the column headings: "ID", "Status", "Created By", "Creation Date", "Last Update Date", "Actions"
2. **GIVEN** I am an authenticated user with T1UAR_M role  \
    **WHEN** I view the paginated table on Role Request Management page  \
    **THEN** the table displays a paginated list of role requests with their corresponding values for "ID", "Status", "Created By", "Creation Date", "Last Update Date"\
    **AND** the "Actions" column contains icons for "Show Role request detail" and "Review Role request" actions on the role request (review icon is visible if the role request is in status OPEN)
3. **GIVEN** I am an authenticated user with T1UAR_M role  \
    **WHEN** I view the paginated table on Role Request Management page  \
    **AND** there are no role requests submitted\
    **THEN** the page displays an empty table with the column headings: "ID", "Status", "Created By", "Creation Date", "Last Update Date", "Actions"
4. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I view the paginated table on the Role Request Management page\
    **AND** I specify search filters (created by, status)\
    **THEN** the system filters the role requests table to display only the items that match the selected filter criteria.
5. **GIVEN** I am an authenticated user with the T1UAR_M role\
    **WHEN** I view the paginated table on the Role Request Management page\
    **AND** I specify the sort criterion (Creation Date)\
    **THEN** the system sorts the role requests table to display items reflecting the sorting criterion.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-6323 - Dataspace Participant - Handling end user's role requests](../README.md) (Epic)

