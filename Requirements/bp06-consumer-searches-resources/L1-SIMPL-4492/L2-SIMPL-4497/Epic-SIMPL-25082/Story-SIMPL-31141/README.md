<!--
key: SIMPL-31141
type: Story
summary: "[UI] A Consumer consults the overview of resource descriptions of my own catalogue returned by a search request via UI"
status: PBI Defined
priority: Low
components: [Search]
parents: [SIMPL-25082]
created: 2026-08-04
updated: 2026-12-01
-->

# SIMPL-31141 - [UI] A Consumer consults the overview of resource descriptions of my own catalogue returned by a search request via UI

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-4497](../../README.md) (L2) › [SIMPL-25082](../README.md) (Epic) › SIMPL-31141 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As** a Consumer

**I want to** consult an overview of the search results from my data space catalogues via UI

**so that** I can decide on further actions.

**Acceptance criteria**

**Given** I am a Consumer that has submitted a quick or advanced search request including catalogues of my own data space

**When** my Governance Authority returns the results

**Then** the results are a list of resource descriptions returned via UI

**And** these resource descriptions match the terms in my search request

**And** these resource descriptions are from one of the selected catalogues in search request from my data space

**and** for each resource description in the list I receive the following infos: Resource Type, Title, Description, Meteadata quality score

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25082 - A Consumer consults the overview of resource descriptions returned by a search request via UI and API](../README.md) (Epic)

