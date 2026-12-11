<!--
key: SIMPL-36370
type: Epic
summary: Automatic loading of the default vocabularies into Vocabulary Manager at startup
status: Defined
priority: Low
epic_name: Automatic loading of the default vocabularies into Vocabulary Manager at startup
requirement_type: [Functional]
parents: [SIMPL-36392]
children: [SIMPL-36435]
created: 2026-11-09
updated: 2026-12-01
-->

# SIMPL-36370 - Automatic loading of the default vocabularies into Vocabulary Manager at startup

> **Trace:** [BP02B · SIMPL-18786](../../../README.md) (L0) › [SIMPL-36391](../../README.md) (L1) › [SIMPL-36392](../README.md) (L2) › SIMPL-36370 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Automatic loading of the default vocabularies into Vocabulary Manager at startup**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** the default vocabularies to be included with Simpl-Open and loaded into Vocabulary Manager automatically at startup,

**so that** schemas are validated against the imported vocabulary content rather than receiving only an unresolved-external warning.

#### Acceptance criteria

##### AC 1. Loading on Startup

**Given** Simpl-Open GA Agent is starting,

**when** the Vocabulary Manager is initialized,

**then** the bundled vocabularies are loaded before dependent schema uploads are accepted.

##### AC 2. No duplication

**Given** the bundled vocabularies have already been loaded,

**when** Simpl-Open restarts or is redeployed,

**then** loading them does not create duplicate vocabulary entries.

##### AC 3. Validation of Schema

**Given** a schema references a term in a bundled namespace,

**when** semantic validation runs,

**then** the term is checked against the imported vocabulary content and validation fails if it is absent or non-compliant.

##### AC 4. Missing Vocabulary

**Given** a schema references an external vocabulary outside the default bundle,

**when** that vocabulary is unavailable in Vocabulary Manager,

**then** the existing unresolved-external warning is returned.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36392 - Simpl-Open loads its default vocabulary bundle into Vocabulary Manager at startup](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-36435 - Default DCAT-AP vocabularies are available after deployment](Story-SIMPL-36435/README.md) (Story)

