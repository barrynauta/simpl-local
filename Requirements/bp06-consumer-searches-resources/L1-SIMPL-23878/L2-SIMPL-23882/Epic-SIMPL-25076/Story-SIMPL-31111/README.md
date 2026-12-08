<!--
key: SIMPL-31111
type: Story
summary: The Governance Authority filters resource descriptions matching a quick search request from own catalogues
status: DevTeam PBI is ready for Implementation check
priority: High
to_integrate: "Yes"
components: [Search]
parents: [SIMPL-25076]
created: 2026-08-03
updated: 2026-12-01
-->

# SIMPL-31111 - The Governance Authority filters resource descriptions matching a quick search request from own catalogues

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-23878](../../../README.md) (L1) › [SIMPL-23882](../../README.md) (L2) › [SIMPL-25076](../README.md) (Epic) › SIMPL-31111 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to provide resource descriptions for a quick search request, belonging to the selected catalogues of the own data space, matching the submitted search terms and complies with the discovery access policies

**so that** the Consumer can consult them.

**Acceptance criteria**

**When** I, the Governance Authority, receive a quick search request from a Consumer of my own data space

**And** the Consumer is authorised with the identity attributes for searching

**Then** I select the resource descriptions belong to one of my catalogues specified in the search query

**And** I filter on those for which at least one of the search terms is found in at least one of its properties

**And** I filter on those for which the Consumer's attributes comply with its discovery access policies and time boundaries

**And** I return this filtered list of resource descriptions

**Note:**

This US is covered with the already implemented quick search request on query-mapper also providing the meta data quality data and only for linkage to the epic.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25076 - The Governance Authority provides resource descriptions matching a quick search request from own catalogues](../README.md) (Epic)

