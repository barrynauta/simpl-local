<!--
key: SIMPL-29181
type: Epic
summary: A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API
status: In Progress
priority: Low
epic_name: A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-27804]
children: [SIMPL-31142, SIMPL-31768]
created: 2026-06-25
updated: 2026-12-03
-->

# SIMPL-29181 - A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-27804](../README.md) (L2) › SIMPL-29181 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI and API**

<!-- field: description -->
## Description

**As a** Consumer

**I want** to consult an overview of the search results from the federated data space catalogues via UI and API

**so that** I can decide on further actions.

**Acceptance criteria**

**Given** I am a Consumer that has submitted a quick or advanced search request to catalogues of federated data spaces

**When** my Governance Authority returns the results

**Then** the results are a list of resource descriptions returned via UI and API

**And** these resource descriptions are retrieved only from the catalogues of federated data spaces specified in my search request

**and** for each resource description in the list I receive the main properties

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27804 - A Consumer consults the overview of resource descriptions returned by a search request from a federated catalogue](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31142 - \[UI\] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via UI](Story-SIMPL-31142/README.md) (Story)
- 🔗 [SIMPL-31768 - \[BE\] A Consumer consults the overview of resource descriptions returned from federated catalogues by a search request via API](Story-SIMPL-31768/README.md) (Story)

