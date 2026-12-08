<!--
key: SIMPL-29080
type: Epic
summary: A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority
status: In Progress
priority: Low
epic_name: A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority
requirement_type: [Functional]
business_process: [6_A_Consumers_search_Resources_on_the_Dataspace]
parents: [SIMPL-28868]
children: [SIMPL-31139]
created: 2026-06-24
updated: 2026-12-03
-->

# SIMPL-29080 - A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-28854](../../README.md) (L1) › [SIMPL-28868](../README.md) (L2) › SIMPL-29080 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **6_A_Consumers_search_Resources_on_the_Dataspace**
>
> Epic Name: **A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** provide resource descriptions for an advanced search request, belonging to the selected federated catalogue of my data space, matching the submitted search terms and complies with the discovery access policies

**so that** the resource description can be provided to the Trusted Governance Authority.

**Acceptance criteria**

**When** I, the Governance Authority, receive an advanced search request from a Trusted Governance Authority

**And** the Consumer's identity attributes are mapped according to the federation-defined attribute mappings

**Then** a list of resource descriptions is returned

**And** the returned list only includes resource descriptions belonging to the catalogue specified in the search query

**And** the returned list only includes resource descriptions whose properties match the search terms for that property

**And** the returned list only includes resource descriptions whose discovery access policies are satisfied considering the mapped identity attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28868 - A Governance Authority provides resource descriptions matching a search request received from a Trusted Governance Authority](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31139 - \[API Implementation\]A Governance Authority provides resource descriptions matching an advanced search request from a Trusted Governance Authority](Story-SIMPL-31139/README.md) (Story)

