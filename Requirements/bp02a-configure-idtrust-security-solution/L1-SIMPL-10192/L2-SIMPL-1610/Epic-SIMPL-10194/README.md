<!--
key: SIMPL-10194
type: Epic
summary: Setup default identity attributes in the Governance Authority Agent
status: Defined
priority: Low
epic_name: Setup default identity attributes in the Governance Authority Agent
requirement_type: [Functional]
components: [IAA]
parents: [SIMPL-1610]
children: [SIMPL-13919, SIMPL-13920, SIMPL-13998]
created: 2025-02-04
updated: 2026-12-01
-->

# SIMPL-10194 - Setup default identity attributes in the Governance Authority Agent

> **Trace:** [BP02A · SIMPL-18783](../../../README.md) (L0) › [SIMPL-10192](../../README.md) (L1) › [SIMPL-1610](../README.md) (L2) › SIMPL-10194 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Setup default identity attributes in the Governance Authority Agent**

<!-- field: description -->
## Description

**As a**

Dataspace Governance Authority

**I want to**

Have a startup procedure that populates the list of built-in identity attributes for Simpl-Open data spaces

**So that**

I can assign these identity attributes to onboarding procedures and participants, but I cannot change these identity attributes in any way.

**Acceptance Criteria:**

1. **GIVEN** that I am a Dataspace Governance authority\
    **WHEN** I install my agent\
    **THEN** I want the Simpl-Open built-in identity attributes to be automatically uploaded\
    **AND** I want these built-in identity attributes to have the properties (a code, a name, a description and an assignable flag) and a flag indicating they are built-in
2. **GIVEN** that I am a Dataspace Governance authority and I have installed my agent without further actions on the identity attributes\
    **WHEN** I retrieve the list of identity attributes\
    **THEN** the list contains the built-in identity attributes with their predefined properties and a flag indicating that they are built in
3. **GIVEN** that I am a Dataspace Governance authority \
    **WHEN** I attempt to update or delete a built-in identity attribute\
    **THEN**  I get an error message stating built-in identity attributes cannot be modified

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-1610 - Defining preconfigured attributes](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-13919 - Governance Authority intialization with built-in identity attributes](Story-SIMPL-13919/README.md) (Story)
- 🔗 [SIMPL-13920 - \[UI\] Prevent Governance Authority from updating or creating built-in identity attributes](Story-SIMPL-13920/README.md) (Story)
- 🔗 [SIMPL-13998 - \[API\] Prevent Governance Authority from updating or creating built-in identity attributes](Story-SIMPL-13998/README.md) (Story)

