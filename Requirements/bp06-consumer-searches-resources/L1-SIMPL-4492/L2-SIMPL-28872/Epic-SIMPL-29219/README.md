<!--
key: SIMPL-29219
type: Epic
summary: "A Governance Authority receives the details of a resource description from a Trustor Governance Authority via API"
status: In Progress
priority: Low
epic_name: "A Governance Authority receives the details of a resource description from a Trustor Governance Authority via API"
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-28872]
children: [SIMPL-31153]
created: 2026-06-26
updated: 2026-12-03
-->

# SIMPL-29219 - A Governance Authority receives the details of a resource description from a Trustor Governance Authority via API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-28872](../README.md) (L2) › SIMPL-29219 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority receives the details of a resource description from a Trustor Governance Authority via API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to receive the details of a resource description from Trustor Governance Authorities in reply to my forwarded requests via API,

**so that** I can provide it to the Consumer.

**Acceptance criteria**

**Given** I, the Governance Authority,  have forwarded to a Trustor Governance Authority a request for the details of a resource description

**And** the request was initiated by a Consumer from my data space

**When** the Trustor Governance Authority provides the details of the requested resource description

**Then** Simpl-Open forwards these to the initiating Consumer

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28872 - A Governance Authority provides the details of a resource description from a federated catalogue](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31153 - A Trusted Governance Authority forwards and receives resource-description details via API](Story-SIMPL-31153/README.md) (Story)

