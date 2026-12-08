<!--
key: SIMPL-29180
type: Epic
summary: A Governance Authority provides a consolidated search result to a Consumer
status: In Progress
priority: Low
epic_name: A Governance Authority provides a consolidated search result to a Consumer
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-28870]
children: [SIMPL-31140]
created: 2026-06-25
updated: 2026-12-03
-->

# SIMPL-29180 - A Governance Authority provides a consolidated search result to a Consumer

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-28856](../../README.md) (L1) › [SIMPL-28870](../README.md) (L2) › SIMPL-29180 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority provides a consolidated search result to a Consumer**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** provide the Consumer with resource descriptions collected from own and federated catalogues that match the submitted search request,

**so that** the Consumer can consult relevant resources across dataspaces.

**Acceptance criteria**

**Given** a Consumer that had submitted a search request

**When** I, the Governance Authority have obtained the results by performing the search on my own catalogues (if relevant)

**And** I have obtained the search results from each involved Trustor Governance Authority

**Then** Simpl-Open consolidates the results of resource descriptions into one list

**And** provide this list to the initiating Consumer

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28870 - A Governance Authority provides resources descriptions matching a search request to a Consumer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31140 - A Governance Authority provides a consolidated search result to a Consumer](Story-SIMPL-31140/README.md) (Story)

