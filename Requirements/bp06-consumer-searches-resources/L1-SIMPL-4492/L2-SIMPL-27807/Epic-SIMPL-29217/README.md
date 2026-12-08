<!--
key: SIMPL-29217
type: Epic
summary: A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API
status: In Progress
priority: Low
epic_name: A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-27807]
children: [SIMPL-31150]
created: 2026-06-26
updated: 2026-12-03
-->

# SIMPL-29217 - A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-27807](../README.md) (L2) › SIMPL-29217 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to handle a request for the details of a resource description from a Trusted Governance Authority,

**so that** the Trusted Governance Authority can provide it to the Consumer.

**Acceptance criteria**

**When** I, the Governance Authority, receive a request for the details of a resource description from a Trusted Governance Authority

**And** the resource description exists in my catalogue

**And** the Consumer's attributes comply with the discovery access policies of the resource description

**Then** Simpl-Open automatically forwards the details of the resource description to the Trusted Governance Authority that requested it.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27807 - A Governance Authority maps the identity attributes for a resource description request received from a Trusted Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31150 - \[API Implementation\] A Governance Authority handles request for the details of a resource description from a Trusted Governance Authority via API](Story-SIMPL-31150/README.md) (Story)

