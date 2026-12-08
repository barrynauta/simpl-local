<!--
key: SIMPL-30844
type: Epic
summary: A Governance Authority maps identity attributes from a request for the details of a resource description
status: In Progress
priority: Low
epic_name: A Governance Authority maps identity attributes from a request for the details of a resource description
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-27807]
children: [SIMPL-31151]
created: 2026-07-28
updated: 2026-12-03
-->

# SIMPL-30844 - A Governance Authority maps identity attributes from a request for the details of a resource description

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-27807](../README.md) (L2) › SIMPL-30844 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority maps identity attributes from a request for the details of a resource description**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** map the identity attributes received along with a request for details of a resource description of an own catalogue from Trusted Governance Authorities

**so that** I can properly evaluate the discovery access policies.

**Acceptance criteria**

**When** I, the Governance Authority receive a valid request for details of a resource description that belongs to an own catalogue via API

**And** the request includes the Customer's public identity attributes

**Then** Simpl-Open shall map the received identity attributes according to the federation-defined attribute mappings

**And** make the mapped attributes available for the evaluation of discovery access policies.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27807 - A Governance Authority maps the identity attributes for a resource description request received from a Trusted Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31151 - A Governance Authority maps identity attributes from a request for the details of a resource description](Story-SIMPL-31151/README.md) (Story)

