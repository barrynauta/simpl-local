<!--
key: SIMPL-24949
type: Epic
summary: Governance Authority marks identity attributes as public
status: Defined
priority: Low
epic_name: Governance Authority marks identity attributes as public
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
parents: [SIMPL-1612]
children: [SIMPL-25007, SIMPL-25008, SIMPL-25086]
created: 2026-03-09
updated: 2026-12-01
-->

# SIMPL-24949 - Governance Authority marks identity attributes as public

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10192](../../README.md) (L1) › [SIMPL-1612](../README.md) (L2) › SIMPL-24949 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority marks identity attributes as public**

<!-- field: description -->
## Description

**As a**

Governance Authority

**I want to**

mark each of my identity attributes as public or non-public

**So that**

I can control which attributes are visible to external Governance Authorities and therefore available for federation mapping.

**Acceptance Criteria**

1. **GIVEN** I am a Governance Authority user with the appropriate roles\
    **WHEN** I mark a custom identity attribute as public or non-public\
    **THEN** the *public* property is updated accordingly
2. **GIVEN** I am a Governance Authority user with the appropriate roles\
    **WHEN** I access the public visibility setting of a built-in identity attribute\
    **THEN** the public attribute is already defined\
    **AND** the *public* property cannot be modified
3. **GIVEN** I am a Governance Authority user with the appropriate roles\
    **WHEN** I list the built-in identity attributes\
    **THEN** only identity attributes related to search and consumption are marked as public

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1612 - Tier 2 identity attributes configuration](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25007 - \[API\] Governance authority manages public identity attributes](Story-SIMPL-25007/README.md) (Story)
- 🔗 [SIMPL-25008 - \[UI\] Governance authority manages public identity attributes](Story-SIMPL-25008/README.md) (Story)
- 🔗 [SIMPL-25086 - Governance Authority to have search and consumption identity attributes marked as public](Story-SIMPL-25086/README.md) (Story)

