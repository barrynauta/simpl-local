<!--
key: SIMPL-31767
type: Story
summary: "[BE] A Consumer consults the overview of resource descriptions returned by a search request via API"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "No"
components: [Search]
parents: [SIMPL-25082]
created: 2026-08-17
updated: 2026-12-01
-->

# SIMPL-31767 - [BE] A Consumer consults the overview of resource descriptions returned by a search request via API

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-4497](../../README.md) (L2) › [SIMPL-25082](../README.md) (Epic) › SIMPL-31767 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As** a Consumer

**I want to** consult an overview of the search results from my data space catalogues via API

**so that** I can decide on further actions.

**Acceptance criteria**

**Given** I am a Consumer that has submitted a quick or advanced search request including catalogues of my own data space

**When** my Governance Authority returns the results

**Then** the results are a list of resource descriptions returned via API

**And** these resource descriptions match the terms in my search request

**And** these resource descriptions are from one of the selected catalogues in search request from my data space

**and** for each resource description in the list I receive the main properties

#### Note

This US is covered with the implementation of \[REDACTED\] for quick search results and \[REDACTED\] for advanced search results and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25082 - A Consumer consults the overview of resource descriptions returned by a search request via UI and API](../README.md) (Epic)

