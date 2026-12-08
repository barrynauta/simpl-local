<!--
key: SIMPL-1719
type: L2 Requirement
summary: A Consumer searches resources in the catalogues of a data space using advanced search
status: Defined
priority: Low
impact_on: Requirements
published: "Yes"
requirement_type: [Functional]
requirement_priority: Must
components: [Federated Catalogue, Search]
release: [Major Release 1.0 Q4-2024-MVP, Minor Release Q3-2024]
parents: [SIMPL-1329]
children: [SIMPL-25075]
created: 2024-07-03
updated: 2026-12-02
-->

# SIMPL-1719 - A Consumer searches resources in the catalogues of a data space using advanced search

> **Trace:** [BP06 · SIMPL-10769](../../README.md) (L0) › [SIMPL-1329](../README.md) (L1) › SIMPL-1719 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional** · Requirement priority: **Must** · Impact on: **Requirements**

<!-- field: description -->
## Description

Simpl-Open shall allow a Consumer to search resources descriptions in the catalogues of a data space via UI and API by:

- Selecting the catalogue for the search;
- Choosing the search method: Advanced search;
- Providing one or more search terms for specific properties of the resource description;
- Selecting the expected level of metadata quality of the search results: minimum metadata quality classification (e.g. only show resources with medium metadata quality classification or higher).

The advanced search method maps the provided search terms to specific properties of the resource description and validates the provided terms with respect to the type and vocabulary of the property.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1329 - A Consumer searches resources in the catalogues of a data space](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-25075 - A Consumer selects a the metadata quality score range for advanced search via a UI or API](Epic-SIMPL-25075/README.md) (Epic)

