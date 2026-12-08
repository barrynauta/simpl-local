<!--
key: SIMPL-431
type: Story
summary: API for quick search into data catalogue
status: Ready for DG Acceptance
priority: Low
release: [Minor Release Q3-2024]
parents: [SIMPL-25076]
created: 2024-05-24
updated: 2026-12-01
-->

# SIMPL-431 - API for quick search into data catalogue

> **Trace:** [BP06 · SIMPL-10769](../../../../README.md) (L0) › [SIMPL-23878](../../../README.md) (L1) › [SIMPL-23882](../../README.md) (L2) › [SIMPL-25076](../README.md) (Epic) › SIMPL-431 (Story)
>
> **Story** · 🟢 **Developed**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

As a Data Consumer

I want to use an API to send a search query containing one or more words that match any property of the self descriptions in the data catalogue.

so that I can, using basic search terms, discover resources published on the catalogue

---

**Technical Detail**

The query requires that we search dynamically all the properties of the Self-Description for the search term(s). We of course could do something like

```java
WITH "yourSearchString" AS searchString// Match nodes of a certain label, e.g., `Person`
MATCH (n:Person)// Filter nodes where any of the specified properties contain the search string
WHERE n.name CONTAINS searchString
   OR n.description CONTAINS searchString
   OR n.title CONTAINS searchString
   OR n.address CONTAINS searchString// Return the matching nodes
RETURN n
```

But this would require that we list all the properties in the Where-Clause. And if the schema of the self-description changes we also need to adjust the query. It is not possible in native cypher to formulate something like "WHERE any(x CONTAINS searchString for x in n.properties)". But there is a plugin called APOC (Awesome Procedures on Cypher) allows for such dynamic queries.

upd: as discussed with the architects on the daily, we will go with adapter-service, with one API endpoint for the quick search

Acceptance Criteria:

- The API call returns no error codes
- Any property can be inserted for the search criteria
- Query passed correctly to server
- The quick search API returns all SD where the given criteria text match with the value of at least one attribute of the graph.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25076 - The Governance Authority provides resource descriptions matching a quick search request from own catalogues](../README.md) (Epic)

