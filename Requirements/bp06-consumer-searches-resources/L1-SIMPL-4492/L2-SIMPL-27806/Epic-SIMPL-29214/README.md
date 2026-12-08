<!--
key: SIMPL-29214
type: Epic
summary: A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API
status: In Progress
priority: Low
epic_name: A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-27806]
children: [SIMPL-31149]
created: 2026-06-26
updated: 2026-12-03
-->

# SIMPL-29214 - A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-27806](../README.md) (L2) › SIMPL-29214 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to route the request for the details of a resource description to the relevant Trustor Governance Authority and provide the Consumer's identity attributes via API,

**so that** requests for the details of the resource description can be executed on behalf of Consumers in the federated data space.

**Acceptance criteria**

**Given** a Consumer requests the details of a resource description available in a federated catalogue

**And** the resource description belongs to a Trustor Governance Authority

**When** the Governance Authority processes the request

**And** the request is forwarded

**Then** the request is routed to the relevant Trustor Governance Authority for execution on behalf of the Consumer

**And** the Consumer identity attributes required for discovery authorisation are provided according to the federation-defined identity mapping.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27806 - A Trusted Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31149 - A Governance Authority forwards a request for the details of a resource description to a Trustor Governance Authority via API](Story-SIMPL-31149/README.md) (Story)

