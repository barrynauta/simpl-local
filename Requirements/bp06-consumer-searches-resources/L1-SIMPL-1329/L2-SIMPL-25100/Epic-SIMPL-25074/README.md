<!--
key: SIMPL-25074
type: Epic
summary: A Consumer selects federated catalogues for advanced search  via UI and API
status: In Progress
priority: Low
epic_name: A Consumer selects federated catalogues for advanced search  via UI and API
requirement_type: [Functional]
parents: [SIMPL-25100]
children: [SIMPL-31103, SIMPL-33465, SIMPL-34211, SIMPL-35874]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25074 - A Consumer selects federated catalogues for advanced search  via UI and API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-1329](../../README.md) (L1) › [SIMPL-25100](../README.md) (L2) › SIMPL-25074 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer selects federated catalogues for advanced search  via UI and API**

<!-- field: description -->
## Description

**As a** Consumer

**I want** to be able to select one or more catalogues from one or more federated data spaces in which the advanced search is performed

**so that** I can find resource descriptions of the selected resource types.

**Acceptance criteria**

**Given** I am authenticated as a Consumer

**And** I have a role authorising searching

**When** I start advanced search

**Then** Simpl-Open allows me to select one or more federated catalogues via UI and API

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25100 - A Consumer searches in the catalogues of a federated data space](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31103 - \[UI\] A Consumer selects federated catalogues for advanced search via UI](Story-SIMPL-31103/README.md) (Story)
- 🔗 [SIMPL-33465 - \[API Implementation\] extend API to request advanced search from query-mapper of GA (xfsc-adv-search)](Story-SIMPL-33465/README.md) (Story)
- 🔗 [SIMPL-34211 - \[API Implementation\] - extend API to request advanced search from query-mapper of GA (queryMapper Adapter)](Story-SIMPL-34211/README.md) (Story)
- 🔗 [SIMPL-35874 - \[UI\] Advanced Search: Use SEARCH Schema for Federated Catalogue Queries](Story-SIMPL-35874/README.md) (Story)

