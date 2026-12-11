<!--
key: SIMPL-25082
type: Epic
summary: A Consumer consults the overview of resource descriptions returned by a search request via UI and API
status: In Progress
priority: Low
epic_name: A Consumer consults the overview of resource descriptions returned by a search request via UI and API
requirement_type: [Functional]
parents: [SIMPL-4497]
children: [SIMPL-250, SIMPL-31141, SIMPL-31767]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25082 - A Consumer consults the overview of resource descriptions returned by a search request via UI and API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-4497](../README.md) (L2) › SIMPL-25082 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer consults the overview of resource descriptions returned by a search request via UI and API**

<!-- field: description -->
## Description

**As** a Consumer

**I want to** consult an overview of the search results from my data space catalogues via UI and API

**so that** I can decide on further actions.

**Acceptance criteria**

**Given** I am a Consumer that has submitted a quick or advanced search request including catalogues of my own data space

**When** my Governance Authority returns the results

**Then** the results are a list of resource descriptions returned via UI and API

**And** these resource descriptions match the terms in my search request

**And** these resource descriptions are from one of the selected catalogues in search request from my data space

**and** for each resource description in the list I receive the main properties

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4497 - A Consumer consults the overview of resource descriptions returned from own catalogues by a search request](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-250 - Show the search result in the UI - UI frontend for XFSC catalogue - Dialog search resource](Story-SIMPL-250/README.md) (Story)
- 🔗 [SIMPL-31141 - \[UI\] A Consumer consults the overview of resource descriptions of my own catalogue returned by a search request via UI](Story-SIMPL-31141/README.md) (Story)
- 🔗 [SIMPL-31767 - \[BE\] A Consumer consults the overview of resource descriptions returned by a search request via API](Story-SIMPL-31767/README.md) (Story)

