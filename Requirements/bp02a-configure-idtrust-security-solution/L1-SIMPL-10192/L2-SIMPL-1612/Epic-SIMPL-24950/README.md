<!--
key: SIMPL-24950
type: Epic
summary: Governance Authority marks identity attributes as federable
status: Defined
priority: Low
epic_name: Governance Authority marks identity attributes as federable
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-1612]
children: [SIMPL-25009, SIMPL-25010, SIMPL-25087]
created: 2026-03-09
updated: 2026-12-01
-->

# SIMPL-24950 - Governance Authority marks identity attributes as federable

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10192](../../README.md) (L1) › [SIMPL-1612](../README.md) (L2) › SIMPL-24950 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority marks identity attributes as federable**

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

mark each of my identity attributes as federable or non-federable

**So that**

I can control which capabilities can be extended to participants of federated data spaces through attribute mapping.

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority user with the appropriate roles\
    **WHEN** I mark a custom identity attribute as federable or non-federable\
    **THEN** the *federable* property of that attribute is updated accordingly
2. **GIVEN** I am a Governance Authority user with the appropriate roles\
    **WHEN** I access the federable setting of a built-in identity attribute\
    **THEN** the federable attribute is already defined\
    **AND** the *federable* property cannot be modified

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1612 - Tier 2 identity attributes configuration](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25009 - \[API\] Governance authority manages federable identity attributes](Story-SIMPL-25009/README.md) (Story)
- 🔗 [SIMPL-25010 - \[UI\] Governance authority manages federable identity attributes](Story-SIMPL-25010/README.md) (Story)
- 🔗 [SIMPL-25087 - Governance Authority to have search and consumption identity attributes marked as federable](Story-SIMPL-25087/README.md) (Story)

