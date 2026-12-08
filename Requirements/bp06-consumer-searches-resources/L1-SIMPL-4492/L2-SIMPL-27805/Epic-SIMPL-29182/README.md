<!--
key: SIMPL-29182
type: Epic
summary: "A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI and API"
status: In Progress
priority: Low
epic_name: "A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI and API"
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-27805]
children: [SIMPL-31148, SIMPL-31770, SIMPL-33885]
created: 2026-06-25
updated: 2026-12-03
-->

# SIMPL-29182 - A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI and API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-27805](../README.md) (L2) › SIMPL-29182 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI and API**

<!-- field: description -->
## Description

| | |
| --- | --- |
| As a | Consumer |
| I want | to consult the details (all properties) of a resource description found by a search from a federated catalogue of a data space via UI and API |
| So that | I can decide on further actions and can start the contract negotiation. |

### Acceptance criteria

| | |
| --- | --- |
| Scenario | Consultation of the details of a resource description found by a search from a federated catalogue of a data space |
| Given | I am a Consumer that has requested the details of a resource description from a federated catalogue of a data space |
| When | my Governance Authority returns the details of requested resource description |
| Then | the Consumer can retrieve all published properties of the requested resource description through the UI and API |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27805 - A Consumer consults the details of a resource description returned by a search request from a federated catalogue](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31148 - \[UI\] A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via UI](Story-SIMPL-31148/README.md) (Story)
- 🔗 [SIMPL-31770 - \[BE\] A Consumer consults the full contents of a resource description returned from a federated catalogue by a search request via API](Story-SIMPL-31770/README.md) (Story)
- 🔗 [SIMPL-33885 - \[API Implementation\] API to get detail of federated resource description (xfsc-adv-search)](Story-SIMPL-33885/README.md) (Story)

