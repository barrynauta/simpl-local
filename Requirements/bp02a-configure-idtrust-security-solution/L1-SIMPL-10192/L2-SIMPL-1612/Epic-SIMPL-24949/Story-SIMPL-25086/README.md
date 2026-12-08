<!--
key: SIMPL-25086
type: Story
summary: Governance Authority to have search and consumption identity attributes marked as public
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24949]
created: 2026-03-12
updated: 2026-12-01
-->

# SIMPL-25086 - Governance Authority to have search and consumption identity attributes marked as public

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1612](../../README.md) (L2) › [SIMPL-24949](../README.md) (Epic) › SIMPL-25086 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance authority,

**I want**

the Simpl-Open built-in identity attributes related to searching and consumption to be marked as public

**So that**

I can ensure that these attributes are always visible to external Governance Authorities and therefore available for federation mapping.

**Acceptance Criteria**

1. **GIVEN** that I install or update a Simpl-Open authority agent\
    **WHEN** I fetch the list of the identity attributes\
    **THEN** the built-in attributes related to searching and consumption are marked as federable (1)

(1) The built-in identity attributes affected by this change are CATALOGUE_SEARCHER (to be added to the list of built-in attributes) and CONSUMER (already present).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24949 - Governance Authority marks identity attributes as public](../README.md) (Epic)

