<!--
key: SIMPL-18166
type: Story
summary: Retrieve full details of a vocabulary version via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16581]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18166 - Retrieve full details of a vocabulary version via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15931](../../../README.md) (L1) › [SIMPL-16809](../../README.md) (L2) › [SIMPL-16581](../README.md) (Epic) › SIMPL-18166 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to retrieve the complete details of a specific vocabulary version via the API

**so that** I can inspect or reuse its structure programmatically

**Acceptance Criteria**

**Positive Scenario - Existing vocabulary version is retrieved successfully**

**Given** I am authenticated as a Governance Authority with API access and authorized for vocabulary management

**And** I have identified an existing vocabulary version

**When** I request full details for that vocabulary version

**Then** the API returns the complete structure and metadata in a machine-readable format

**Negative Scenario - Requested vocabulary version does not exist**

**Given** I am authenticated as a Governance Authority with API access and authorized for vocabulary management

**When** I request full details for a vocabulary version that does not exist

**Then** the API returns an error indicating that the requested vocabulary version could not be found

Note:

- authorization and authentication are handled in \[REDACTED\]
- Endpoint would be: \`/vocabularies/{vocabularyName}/versions/{version}\`

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16581 - The Governance Authority retrieves details of a vocabulary via UI and API](../README.md) (Epic)

