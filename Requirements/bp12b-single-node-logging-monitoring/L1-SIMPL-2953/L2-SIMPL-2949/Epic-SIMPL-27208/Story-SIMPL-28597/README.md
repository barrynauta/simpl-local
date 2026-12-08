<!--
key: SIMPL-28597
type: Story
summary: Data Provider logs business actions performed on consent assertions
status: DevTeam PBI is ready for Implementation check
priority: Medium
to_integrate: "Yes"
parents: [SIMPL-27208]
created: 2026-06-05
updated: 2026-12-01
-->

# SIMPL-28597 - Data Provider logs business actions performed on consent assertions

> **Trace:** [BP12B · SIMPL-10777](../../../../README.md) (L0) › [SIMPL-2953](../../../README.md) (L1) › [SIMPL-2949](../../README.md) (L2) › [SIMPL-27208](../README.md) (Epic) › SIMPL-28597 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

automatically store a business log of all creation, withdrawal, and reactivation operations performed on any consent assertion, including the reason behind each status change

**So that**

I can ensure accountability and traceability of the consent assertion lifecycle management.

**Acceptance Criteria:**

1. **GIVEN** I am a Data Provider user who has created a consent assertion\
    **WHEN** the creation is confirmed\
    **THEN** a business log of the creation is created (business operation CONSENT_ASSERTION_CREATED (1))\
    **AND** the business log contains the username, the identifier, the name, type and metadata of the assertion
2. **GIVEN** I am a Data Provider user who has withdrawn a consent assertion\
    **WHEN** the withdrawal is confirmed\
    **THEN** a business log of the withdrawal is created (business operation CONSENT_ASSERTION_WITHDRAWN (1))\
    **AND** the business log contains the username, the identifier, the name, type and metadata of the assertion\
    **AND** the reason provided for the withdrawal
3. **GIVEN** I am a Data Provider user who has reactivated a consent assertion\
    **WHEN** the reactivation is confirmed\
    **THEN** a business log of the reactivation is created (business operation CONSENT_ASSERTION_ACTIVATED (1))\
    **AND** the business log contains the username, the identifier, the name, type and metadata of the assertion\
    **AND** the reason provided for the reactivation

(1) Note: after the upgrade of the new logging library in SIMPL-33480, all business operations are in lower case format.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27208 - Data provider logs business actions performed on consent assertions](../README.md) (Epic)

