<!--
key: SIMPL-18168
type: Story
summary: Retrieve version history of a vocabulary via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16584]
created: 2025-09-10
updated: 2026-12-07
-->

# SIMPL-18168 - Retrieve version history of a vocabulary via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16810](../../README.md) (L2) › [SIMPL-16584](../README.md) (Epic) › SIMPL-18168 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to retrieve the full version history of a specific vocabulary via the API

**so that** I can review how that vocabulary has evolved over time and use that history in external integrations or audits

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority via API with valid credentials

**And** I have identified an existing vocabulary

**When** I request the full version history of a vocabulary

**Then** the API returns a structured list of all versions with metadata needed for comparison

**Negative Scenario - Requested vocabulary does not exist**

**Given** I am authenticated as a Governance Authority via API with valid credentials

**And** I request the version history of a vocabulary that does not exist

**When** the API processes my request

**Then** the API returns an error indicating that the requested vocabulary could not be found

Note:

Authentication and authorization are handled in this epic: \[REDACTED\]

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16584 - The Governance Authority consults the version history of a vocabulary via UI and API](../README.md) (Epic)

