<!--
key: SIMPL-31768
type: Story
summary: "[BE] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via API"
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Search]
parents: [SIMPL-29181]
created: 2026-08-17
updated: 2026-12-01
-->

# SIMPL-31768 - [BE] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via API

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-4492](../../../README.md) (L1) › [SIMPL-27804](../../README.md) (L2) › [SIMPL-29181](../README.md) (Epic) › SIMPL-31768 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Consumer

**I want** to consult an overview of the search results from the federated data space catalogues via API

**so that** I can decide on further actions.

**Acceptance criteria**

**Given** I am a Consumer that has submitted a quick or advanced search request to catalogues of federated data spaces

**When** my Governance Authority returns the results

**Then** the results are a list of resource descriptions grouped via catalogue returned via API

**And** these resource descriptions are retrieved only from the selected catalogues of federated data spaces specified in my search request

**and** each catalogue is showing the resource description in a list in a tab of its own.

**AC 2** - Negative Path (some catalogues return an error code)

**Given** I am a Consumer that has submitted a quick or advanced search request to catalogues of federated data spaces

**When** some catalogues returns an error code instead of a list of resource descriptions

**Then** the results are a list of resource descriptions grouped via catalogue returned via API

**And**

each catalogue is showing the results in a tab of its own

**And**

where error codes are returned and an empty table is displayed with a message box with the error code returned from the catalogue

Note

This US is covered with the implementation of \[REDACTED\] for quick search results and \[REDACTED\] for advanced search results and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29181 - A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API](../README.md) (Epic)

