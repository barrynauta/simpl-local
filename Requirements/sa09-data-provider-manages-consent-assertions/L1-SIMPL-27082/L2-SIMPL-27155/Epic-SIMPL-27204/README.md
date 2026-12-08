<!--
key: SIMPL-27204
type: Epic
summary: Data Provider creates a contract consent assertion
status: Defined
priority: Low
epic_name: Data Provider creates a contract consent assertion
requirement_type: [Functional]
parents: [SIMPL-27155]
children: [SIMPL-28590]
created: 2026-05-06
updated: 2026-12-01
-->

# SIMPL-27204 - Data Provider creates a contract consent assertion

> **Trace:** [SA09 · SIMPL-26074](../../../README.md) (L0) › [SIMPL-27082](../../README.md) (L1) › [SIMPL-27155](../README.md) (L2) › SIMPL-27204 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Data Provider creates a contract consent assertion**

<!-- field: description -->
## Description

**As a**

Data Provider

**I want to**

create a contract consent assertion providing its name, description, metadata, and the Consumer party bound by that contract

**So that**

the assertion can be linked to a specific contract and its status can be used to enforce access control decisions exclusively for the bound Consumer

**Acceptance Criteria:**

1. **GIVEN** I am a Data Provider, wanting to create contract consent assertion during contract establishment\
    **WHEN** I create a consent assertion of type CONTRACT\
    **AND** specify the Consumer party bound by the contract\
    **THEN** the assertion is saved with the provided attributes, metadata, and party information\
    **AND** its status is set to ACTIVE

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27155 - Data Provider creates contract consent assertions for shared data resources](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28590 - \[API\] Data Provider creates a contract consent assertion](Story-SIMPL-28590/README.md) (Story)

