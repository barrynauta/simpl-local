<!--
key: SIMPL-25076
type: Epic
summary: The Governance Authority provides resource descriptions matching a quick search request from own catalogues
status: In Progress
priority: Low
epic_name: The Governance Authority provides resource descriptions matching a quick search request from own catalogues
requirement_type: [Functional]
parents: [SIMPL-23882]
children: [SIMPL-178, SIMPL-329, SIMPL-431, SIMPL-1251, SIMPL-31111]
created: 2026-03-12
updated: 2026-12-03
-->

# SIMPL-25076 - The Governance Authority provides resource descriptions matching a quick search request from own catalogues

> **Trace:** [BP06 · SIMPL-10769](../../../README.md) (L0) › [SIMPL-23878](../../README.md) (L1) › [SIMPL-23882](../README.md) (L2) › SIMPL-25076 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority provides resource descriptions matching a quick search request from own catalogues**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to provide resource descriptions for a quick search request, belonging to the selected catalogues of the own data space, matching the submitted search terms and complies with the discovery access policies

**so that** the Consumer can consult them.

**Acceptance criteria**

**When** I, the Governance Authority, receive a quick search request from a Consumer of my own data space

**And** the Consumer is authorised with the identity attributes for searching

**Then** a list of resource descriptions is returned

**And** the returned list only includes resource descriptions belonging to the catalogue of my own data space

**And** the returned list only includes resource descriptions for which at least one of the properties match the search terms

**And** the returned list only includes resource descriptions whose discovery access policies are satisfied

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-23882 - The Governance Authority provides resource descriptions matching a search request from own catalogues](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-178 - Make call to catalogue service to allow search of registered offering.](Story-SIMPL-178/README.md) (Story)
- 🔗 [SIMPL-329 - \[API\] API for the data catalogue](Story-SIMPL-329/README.md) (Story)
- 🔗 [SIMPL-431 - API for quick search into data catalogue](Story-SIMPL-431/README.md) (Story)
- 🔗 [SIMPL-1251 - Enforce policy on search filtering](Story-SIMPL-1251/README.md) (Story)
- 🔗 [SIMPL-31111 - The Governance Authority filters resource descriptions matching a quick search request from own catalogues](Story-SIMPL-31111/README.md) (Story)

