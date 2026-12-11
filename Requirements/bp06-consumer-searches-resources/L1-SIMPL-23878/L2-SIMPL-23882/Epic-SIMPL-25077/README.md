<!--
key: SIMPL-25077
type: Epic
summary: The Governance Authority provides resource descriptions matching an advanced search request from own catalogues
status: Defined
priority: Low
epic_name: The Governance Authority provides resource descriptions matching an advanced search request from own catalogues
requirement_type: [Functional]
parents: [SIMPL-23882]
children: [SIMPL-315, SIMPL-1250, SIMPL-31112]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25077 - The Governance Authority provides resource descriptions matching an advanced search request from own catalogues

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-23878](../../README.md) (L1) › [SIMPL-23882](../README.md) (L2) › SIMPL-25077 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority provides resource descriptions matching an advanced search request from own catalogues**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to provide resource descriptions for an advanced search request, belonging to the selected catalogue of the own data space, matching the submitted search terms and complies with the discovery access policies

**so that** the Consumer can consult them.

**Acceptance criteria**

**When** I, the Governance Authority, receive an advanced search request from a Consumer of my own data space

**And** the Consumer is authorised with the identity attributes for searching

**Then** a list of resource descriptions is returned

**And** the returned list only includes resource descriptions belonging to the catalogue of my own data space

**And** the returned list only includes resource descriptions whose properties match the search terms for that property

**And** the returned list only includes resource descriptions whose discovery access policies are satisfied

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23882 - The Governance Authority provides resource descriptions matching a search request from own catalogues](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-315 - Provide predefined Query for Search](Story-SIMPL-315/README.md) (Story)
- 🔗 [SIMPL-1250 - API Advance Search](Story-SIMPL-1250/README.md) (Story)
- 🔗 [SIMPL-31112 - The Governance Authority filters resource descriptions matching an advanced search request from own catalogues](Story-SIMPL-31112/README.md) (Story)

