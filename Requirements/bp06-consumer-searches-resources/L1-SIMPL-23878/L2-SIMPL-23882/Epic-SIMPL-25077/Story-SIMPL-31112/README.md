<!--
key: SIMPL-31112
type: Story
summary: The Governance Authority filters resource descriptions matching an advanced search request from own catalogues
status: PBI Defined
priority: High
components: [Search]
parents: [SIMPL-25077]
created: 2026-08-03
updated: 2026-12-01
-->

# SIMPL-31112 - The Governance Authority filters resource descriptions matching an advanced search request from own catalogues

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-23878](../../../README.md) (L1) › [SIMPL-23882](../../README.md) (L2) › [SIMPL-25077](../README.md) (Epic) › SIMPL-31112 (Story)
>
> **Story** · ⚪ **Planned**

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to provide resource descriptions for an advanced search request, belonging to the selected catalogue of the own data space, matching the submitted search terms and complying with the discovery access policies

**so that** the Consumer can consult them.

**Acceptance criteria**

**When** I, the Governance Authority, receive a advanced search request from a Consumer of my own data space

**And** the Consumer is authorised with the identity attributes for searching

**Then** I select the resource descriptions belonging to my selected catalogue specified in the search query

**And** I filter on those for which each search term is found in the property to which it was submitted

**And** I filter on those for which the Consumer's attributes comply with its discovery access policies and time boundaries

**And** I return this filtered list of resource descriptions

#####

**Note:**

This US is covered with the already implemented advanced search request on query-mapper also providing the meta data quality data and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25077 - The Governance Authority provides resource descriptions matching an advanced search request from own catalogues](../README.md) (Epic)

