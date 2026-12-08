<!--
key: SIMPL-18194
type: Story
summary: Receive vocabulary validation report via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16628]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18194 - Receive vocabulary validation report via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15936](../../../README.md) (L1) › [SIMPL-16016](../../README.md) (L2) › [SIMPL-16628](../README.md) (Epic) › SIMPL-18194 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** the API to return a detailed validation report when I submit a vocabulary creation or new version creation request,

**so that** integrations can process validation feedback programmatically.

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority user

**and** I submit a vocabulary creation or new version creation request via the API

**when** the submitted vocabulary contains syntax or semantic errors

**then** the API response returns a structured report listing all errors with detailed descriptions and location

**Given** I am authenticated as a Governance Authority user

**and** I submit a vocabulary creation or new version creation request via the API

**when** the submitted vocabulary does not contain syntax or semantic errors

**then** the API confirms successful validation as part of the creation or version creation response without separate error details.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16628 - The Governance Authority receives a vocabulary validation report](../README.md) (Epic)

