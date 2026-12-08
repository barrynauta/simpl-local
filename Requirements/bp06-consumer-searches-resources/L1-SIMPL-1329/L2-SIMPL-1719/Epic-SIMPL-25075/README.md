<!--
key: SIMPL-25075
type: Epic
summary: A Consumer selects a the metadata quality score range for advanced search via a UI or API
status: Defined
priority: Low
epic_name: A Consumer selects a the metadata quality score range for advanced search via a UI or API
requirement_type: [Functional]
parents: [SIMPL-1719]
children: [SIMPL-29291, SIMPL-29293, SIMPL-30600]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25075 - A Consumer selects a the metadata quality score range for advanced search via a UI or API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-1329](../../README.md) (L1) › [SIMPL-1719](../README.md) (L2) › SIMPL-25075 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer selects a the metadata quality score range for advanced search via a UI or API**

<!-- field: description -->
## Description

**As** a Consumer,

**I want** to search resource descriptions in the catalogue of a data space via UI and API by:

- Selecting the catalogue for the search;
- Choosing the search method: Advanced search;
- Providing one ore more search terms;
- Selecting the expected level of metadata quality of the search results: minimum metadata quality classification (e.g. only show resources with medium metadata quality classification or higher).

**so that** the matching resource descriptions can be viewed by the Consumer.

—

**Acceptance Criteria:**

**Given** I am authenticated as a Consumer and authorised to search

**When** I search resources in the catalogue of a data space using advanced search via UI or API

**Then** Simpl-Open matches the search terms with the specific properties of the resource description in the selected catalogue

**And** filters the resources based on the expected level of metadata quality.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1719 - A Consumer searches resources in the catalogues of a data space using advanced search](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-29291 - \[API\] Consumer use advanced search with quality filter (minimum score and classification)](Story-SIMPL-29291/README.md) (Story)
- 🔗 [SIMPL-29293 - \[UI\] Provider use advanced search with quality filter (minimum score and classification)](Story-SIMPL-29293/README.md) (Story)
- 🔗 [SIMPL-30600 - \[API\] Provider use advanced search with quality filter (minimum score and classification)(xfsc-adv-search)](Story-SIMPL-30600/README.md) (Story)

