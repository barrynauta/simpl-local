<!--
key: SIMPL-13998
type: Story
summary: "[API] Prevent Governance Authority from updating or creating built-in identity attributes"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-10194]
created: 2025-06-06
updated: 2026-12-01
-->

# SIMPL-13998 - [API] Prevent Governance Authority from updating or creating built-in identity attributes

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1610](../../README.md) (L2) › [SIMPL-10194](../README.md) (Epic) › SIMPL-13998 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for managing data space identity attributes (`IATTR_M` role)

**I want**

to be prevented from editing built-in identity attributes,

**So that**

I ensure that built-in identity attributes remain unchanged and the data space remains compliant with the SIMPL-Open standard.

**Acceptance Criteria**

1. **GIVEN** that I am a user with the `IATTR_M` role, wanting to delete an identity attribute\
    **AND** the identity attribute corresponds to a built-in attribute\
    **WHEN** I DELETE `/identityAttributes/{identityAttributeId}`\
    **THEN** I want to receive a 400 Bad Request error stating "A built-in identity attribute cannot be deleted"
2. **GIVEN** that I am a user with the `IATTR_M` role, wanting to update an identity attribute\
    **AND** the identity attribute corresponds to a built-in attribute\
    **WHEN** I PUT `/identityAttributes/{identityAttributeId}`\
    **THEN** I want to receive a 400 Bad Request error stating "A built-in identity attribute cannot be updated"
3. **GIVEN** that I am a user with the `IATTR_M` role, wanting to create an identity attribute\
    **WHEN** I POST to `/identityAttributes`\
    **THEN** the the built-in flag is not part of the allowed input parameters and is ignored
4. **GIVEN** that I am a user with the `IATTR_M` role, wanting to import a list of identity attributes\
    **WHEN** I POST to `/identityAttributes/import`\
    **THEN** the the built-in flag is not part of the allowed input parameters and is ignored

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10194 - Setup default identity attributes in the Governance Authority Agent](../README.md) (Epic)

