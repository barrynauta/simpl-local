<!--
key: SIMPL-18175
type: Story
summary: Update vocabulary status via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16631]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18175 - Update vocabulary status via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15935](../../../README.md) (L1) › [SIMPL-16009](../../README.md) (L2) › [SIMPL-16631](../README.md) (Epic) › SIMPL-18175 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to update a vocabulary status via the API

**so that** I can manually set it to `ACTIVE` or `DEPRECATED`

**Acceptance Criteria**

**Given** I am authenticated and authorised as a Governance Authority

**When** I request a status change for a specific vocabulary via the API

**Then** the API updates the vocabulary status to the requested value (`ACTIVE` or `DEPRECATED`)

**And** responds with the updated vocabulary metadata

**Negative Scenario - Requested vocabulary does not exist**

**Given** I am authenticated and authorised as a Governance Authority

**And** the vocabulary I want to update does not exist

**When** I request a status change for that vocabulary via the API

**Then** the API returns an error indicating that the requested vocabulary could not be found

**Negative Scenario - Requested vocabulary status is not supported**

**Given** I am authenticated and authorised as a Governance Authority

**And** the vocabulary I want to update exists

**When** I request a status change using a value other than \`ACTIVE\` or \`DEPRECATED\`

**Then** the API rejects the request with a validation error

**And** the vocabulary status remains unchanged

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16631 - The Governance Authority deprecates a vocabulary via UI and API](../README.md) (Epic)

