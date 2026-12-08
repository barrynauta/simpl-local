<!--
key: SIMPL-315
type: Story
summary: Provide predefined Query for Search
status: DevTeam PBI is ready for Implementation check
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-25077]
created: 2024-05-07
updated: 2026-12-01
-->

# SIMPL-315 - Provide predefined Query for Search

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-23878](../../../README.md) (L1) › [SIMPL-23882](../../README.md) (L2) › [SIMPL-25077](../README.md) (Epic) › SIMPL-315 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

'+**As a**+ service consumer **I want** to insert a query for a service resource **so that** I can perform such a query on the catalogue.

**Linked Sovereign X US ID:** TAE_US_200, TAE_US_197

+**Technical specification:**+

For the demo create template queries to be used to search in the catalog. The queries are written in the form of [cypher queries](https://en.wikipedia.org/wiki/Cypher_%28query_language%29). Those queries are used to search the Neo4j-DB of the catalog. The queries should cover those use cases:

- Search for the Self-Description that contains the specified substring in the title
- Search for all Self-Description from a specific provider
- Show only the Self-Description with a price of 0
- ....

**A description of the structure of the SD is decribed here.**

+**Acceptance Criteria:**+

1. **The queries are syntactically correct**
2. **The queries return the correct Self-Description from the catalog**
3. **The queries are documented in confluence**

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25077 - The Governance Authority provides resource descriptions matching an advanced search request from own catalogues](../README.md) (Epic)

