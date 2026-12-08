<!--
key: SIMPL-31114
type: Story
summary: A Governance Authority maps identity attributes from a federated search request
status: PBI INTERNAL QA
priority: Low
components: [Search]
parents: [SIMPL-29159]
created: 2026-08-03
updated: 2026-12-04
-->

# SIMPL-31114 - A Governance Authority maps identity attributes from a federated search request

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-28854](../../../README.md) (L1) › [SIMPL-28867](../../README.md) (L2) › [SIMPL-29159](../README.md) (Epic) › SIMPL-31114 (Story)
>
> **Story** · 🟡 **In development**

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

Note:

This US is covered with the implementation of Simpl-34213 for quick search and Simpl-34211 for advanced search where the identity attributes of the consumer are extracted in conjunction with Simpl-31138 for quick search and Simpl-31139 for advanced search where the mapping of the identity attributes to the trustor GA is done and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29159 - A Governance Authority maps identity attributes from a federated search request](../README.md) (Epic)

