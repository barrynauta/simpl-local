<!--
key: SIMPL-25072
type: Epic
summary: A Consumer selects a the metadata quality score range for quick search via a UI or API
status: Defined
priority: Low
epic_name: A Consumer selects a the metadata quality score range for quick search via a UI or API
requirement_type: [Functional]
parents: [SIMPL-469]
children: [SIMPL-28428, SIMPL-29292, SIMPL-30598]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25072 - A Consumer selects a the metadata quality score range for quick search via a UI or API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-1329](../../README.md) (L1) › [SIMPL-469](../README.md) (L2) › SIMPL-25072 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer selects a the metadata quality score range for quick search via a UI or API**

<!-- field: description -->
## Description

**As** a Consumer,

**I want** to search resource descriptions in the catalogue of a data space via UI and API by:

- Selecting the catalogue for the search;
- Choosing the search method: Quick search;
- Providing one ore more search terms;
- Selecting the expected level of metadata quality of the search results: minimum metadata quality classification (e.g. only show resources with medium metadata quality classification or higher).

**so that** the matching resource descriptions can be viewed by the Consumer.

—

**Acceptance Criteria:**

**Given** I am authenticated as a Consumer and authorised to search

**When** I search resources in the catalogue of a data space using quick search via UI or API

**Then** Simpl-Open matches the search terms with any of the properties of the resource description in the selected catalogue

**And** filters the resources based on the expected level of metadata quality.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-469 - A Consumer searches resource descriptions in the catalogues of a data space using quick search](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28428 - \[API\] Consumer use quick search with quality filter (minimum score and classification)](Story-SIMPL-28428/README.md) (Story)
- 🔗 [SIMPL-29292 - \[UI\] Provider use quick search with quality filter (minimum score and classification)](Story-SIMPL-29292/README.md) (Story)
- 🔗 [SIMPL-30598 - \[API\] Provider use quick search with quality filter (minimum score and classification)(xfsc-adv-search)](Story-SIMPL-30598/README.md) (Story)

