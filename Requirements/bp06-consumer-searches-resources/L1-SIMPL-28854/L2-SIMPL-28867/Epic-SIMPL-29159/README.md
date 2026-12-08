<!--
key: SIMPL-29159
type: Epic
summary: "A Governance Authority maps identity attributes from a federated search request"
status: In Progress
priority: Low
epic_name: "A Governance Authority maps identity attributes from a federated search request"
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-28867]
children: [SIMPL-31114]
created: 2026-06-25
updated: 2026-12-04
-->

# SIMPL-29159 - A Governance Authority maps identity attributes from a federated search request

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-28854](../../README.md) (L1) › [SIMPL-28867](../README.md) (L2) › SIMPL-29159 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority maps identity attributes from a federated search request**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** map the identity attributes received along with a search request from Trusted Governance Authorities

**so that** I can properly evaluate the discovery access policies.

**Acceptance criteria**

**When** I, the Governance Authority receive a valid federated search request via API

**And** the request includes the Customer's public identity attributes

**Then** Simpl-Open shall map the received identity attributes according to the federation-defined attribute mappings

**And** make the mapped attributes available for the evaluation of discovery access policies.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28867 - A Governance Authority maps the identity attributes for a search received from a Trusted Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31114 - A Governance Authority maps identity attributes from a federated search request](Story-SIMPL-31114/README.md) (Story)

