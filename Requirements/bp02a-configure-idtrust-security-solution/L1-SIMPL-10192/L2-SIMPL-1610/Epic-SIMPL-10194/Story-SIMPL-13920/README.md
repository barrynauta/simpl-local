<!--
key: SIMPL-13920
type: Story
summary: "[UI] Prevent Governance Authority from updating or creating built-in identity attributes"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-10194]
created: 2025-06-03
updated: 2026-12-01
-->

# SIMPL-13920 - [UI] Prevent Governance Authority from updating or creating built-in identity attributes

> **Trace:** [BP02A · SIMPL-18783](../../../../README.md) (L0) › [SIMPL-10192](../../../README.md) (L1) › [SIMPL-1610](../../README.md) (L2) › [SIMPL-10194](../README.md) (Epic) › SIMPL-13920 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

user responsible for managing data space identity attributes (`IATTR_M` role), viewing the list of identity attributes in the data space,

**I want**

to be prevented from editing built-in identity attributes,

**So that**

I ensure that built-in identity attributes remain unchanged and the data space remains compliant with the SIMPL-Open standard.

**Acceptance Criteria**

1. **GIVEN** that I am a user with IATTR_M role, responsible for managing identity attributes\
    **WHEN** viewing the list of identity attributes\
    **THEN** I want the edit and delete button to be hidden when an identity attribute is built-in *(see attached screenshot)*
2. **GIVEN** that I am a user with IATTR_M role, responsible for managing identity attributes\
    **WHEN** viewing the list of identity attributes\
    **THEN** I want to be able to filter by built-in identity attributes

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-10194 - Setup default identity attributes in the Governance Authority Agent](../README.md) (Epic)

