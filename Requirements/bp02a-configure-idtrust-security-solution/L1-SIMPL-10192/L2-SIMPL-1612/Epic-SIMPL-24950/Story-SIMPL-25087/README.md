<!--
key: SIMPL-25087
type: Story
summary: Governance Authority to have search and consumption identity attributes marked as federable
status: Ready for DG Acceptance
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-24950]
created: 2026-03-12
updated: 2026-12-01
-->

# SIMPL-25087 - Governance Authority to have search and consumption identity attributes marked as federable

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1612](../../README.md) (L2) › [SIMPL-24950](../README.md) (Epic) › SIMPL-25087 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Dataspace Governance authority,

**I want**

the Simpl-Open built-in identity attributes related to searching and consumption to be marked as federable

**So that**

I can ensure that these attributes can be mapped to federated trusted authorities identity attributes to provide these capabilities to trusted participants

**Acceptance Criteria**

1. **GIVEN** that I install or update a Simpl-Open authority agent\
    **WHEN** I fetch the list of the identity attributes\
    **THEN** the built-in attributes related to searching and consumption are marked as federable (1)

(1) The built-in identity attributes affected by this change are CATALOGUE_SEARCHER (to be added to the list of built-in attributes) and CONSUMER (already present).

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24950 - Governance Authority marks identity attributes as federable](../README.md) (Epic)

