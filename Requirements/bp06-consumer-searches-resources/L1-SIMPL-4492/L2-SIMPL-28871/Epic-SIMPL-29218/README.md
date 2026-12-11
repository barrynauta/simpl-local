<!--
key: SIMPL-29218
type: Epic
summary: A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it
status: In Progress
priority: Low
epic_name: A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-28871]
children: [SIMPL-31152]
created: 2026-06-26
updated: 2026-12-03
-->

# SIMPL-29218 - A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-4492](../../README.md) (L1) › [SIMPL-28871](../README.md) (L2) › SIMPL-29218 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to automatically provide the details of a resource description to the Trusted Governance Authority that requested it via API

**so that** the Trusted Governance Authority can provide it to the Consumer.

**Acceptance criteria**

**Given** I, the Governance Authority, have received from a Trusted Governance Authority a request for the details of a resource description returned by a previous search request

**And** the selected resource description belongs to one of my catalogues

**And** I have mapped the identity attributes received along with the request as per the identity mapping defined for this Trusted Governance Authority

**When** I get the details of this resource description from the relevant catalogue

**Then** Simpl-Open verifies that \*\* the mapped identity attributes comply with the discovery access policies of the resource description

**And** Simpl-Open automatically forwards the resource description to the requesting Trusted Governance Authority via API

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28871 - A Governance Authority provides the details of a resource description to a Trusted Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31152 - A Governance Authority provides the details of resource description for a forwarded request to the Trusted Governance Authority requesting it](Story-SIMPL-31152/README.md) (Story)

