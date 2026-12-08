<!--
key: SIMPL-469
type: L2 Requirement
summary: "A Consumer searches resource descriptions in the catalogues of a data space using quick search"
status: Defined
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [Federated Catalogue, Search]
release: [Major Release 1.0 Q4-2024-MVP, Minor Release Q3-2024]
parents: [SIMPL-1329]
children: [SIMPL-25070, SIMPL-25072]
created: 2024-05-28
updated: 2026-12-02
-->

# SIMPL-469 - A Consumer searches resource descriptions in the catalogues of a data space using quick search

> **Trace:** [BP06 · SIMPL-10769](../../README.md) (L0) › [SIMPL-1329](../README.md) (L1) › SIMPL-469 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl-Open shall allow a Consumer to search resource descriptions in the catalogues of a data space via UI and API by:

- Selecting the catalogue for the search;
- Choosing the search method: quick or advanced;
- Providing one ore more search terms;
- Selecting the expected level of metadata quality of the search results: minimum metadata quality classification (e.g. only show resources with medium metadata quality classification or higher).

The quick search method maps the provided search terms to any of the properties of the resource description.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1329 - A Consumer searches resources in the catalogues of a data space](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-25070 - A Consumer selects one or more catalogues of the data space for quick search via a UI or API](Epic-SIMPL-25070/README.md) (Epic)
- 🔗 [SIMPL-25072 - A Consumer selects a the metadata quality score range for quick search via a UI or API](Epic-SIMPL-25072/README.md) (Epic)

