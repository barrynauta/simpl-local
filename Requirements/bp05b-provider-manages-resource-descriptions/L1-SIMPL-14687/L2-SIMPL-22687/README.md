<!--
key: SIMPL-22687
type: L2 Requirement
summary: The Governance Authority evaluates the metadata quality of a new resource description or a new version of a resource description
status: Defined
priority: Low
published: "Yes"
requirement_type: [Functional]
parents: [SIMPL-14687]
children: [SIMPL-24060]
created: 2026-01-02
updated: 2026-12-01
-->

# SIMPL-22687 - The Governance Authority evaluates the metadata quality of a new resource description or a new version of a resource description

> **Trace:** [BP05B · SIMPL-10768](../../README.md) (L0) › [SIMPL-14687](../README.md) (L1) › SIMPL-22687 (L2)
>
> **L2 Requirement** · PUBLISHED IN WEB SITE: **Yes** · Requirement Type: **Functional**

<!-- field: description -->
## Description

Simpl-Open shall support the Governance Authority to automatically evaluate the metadata quality of a submitted resource description by calculating and storing:

- Metadata quality overall score;
- Metadata quality dimension score for each dimension;
- Metadata quality classification for the metadata quality overall score;
- Metadata quality classification for each dimension.

The calculated metadata quality scores represent the current evaluation of the resource description based on the active metadata quality and governance rules and replace any previously calculated scores. Historical or versioned metadata quality evaluations are not required to be retained.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14687 - The Governance Authority publishes a Resource description](../README.md) (L1 Requirement)

**Children**

- 🔗 [SIMPL-24060 - The Governance Authority evaluates the metadata quality of a Resource description](Epic-SIMPL-24060/README.md) (Epic)

