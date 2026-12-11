<!--
key: SIMPL-29156
type: Epic
summary: A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API
status: In Progress
priority: Low
epic_name: A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-27800]
children: [SIMPL-31113]
created: 2026-06-25
updated: 2026-12-04
-->

# SIMPL-29156 - A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-28853](../../README.md) (L1) › [SIMPL-27800](../README.md) (L2) › SIMPL-29156 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API**

<!-- field: description -->
## Description

**As a** Trusted Governance Authority,

**I want to** route search requests to the relevant Trustor Governance Authorities and provide the Consumer's identity attributes via API,

**so that** federated catalogue searches can be executed on behalf of Consumers across dataspaces.

**Acceptance criteria**

**When** I, the Trusted Governance authority receive a valid search request

**And** one or more federated catalogue is selected

**Then** Simpl-Open shall forward the search request to each relevant Trustor Governance Authority via API

**And** include the federated catalogues associated with that Trustor Governance Authority

**And** include the Consumer's public identity attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27800 - A Trusted Governance Authority forwards a search request to a Trustor Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31113 - A Trusted Governance Authority forwards federated search requests to Trustor Governance Authorities via API](Story-SIMPL-31113/README.md) (Story)

