<!--
key: SIMPL-18190
type: Story
summary: Automatic versioning of vocabularies via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-17432]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18190 - Automatic versioning of vocabularies via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15937](../../../README.md) (L1) › [SIMPL-17391](../../README.md) (L2) › [SIMPL-17432](../README.md) (Epic) › SIMPL-18190 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** have the API automatically assign the next version identifier when I create a new version of an existing vocabulary,

**so that** version numbering remains consistent and traceable without manual input.

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**and** the vocabulary I want to update exists

**when** I submit a new version request with updated content via the API

**then** the system automatically assigns the subsequent version number based on the applicable versioning algorithm as part of that request

**and** the API response confirms the assigned version number

**and** no manual version number is required in the request

**Negative Scenario - Manual version number is provided in the request**

**Given** I am authenticated as a Governance Authority user with a role authorising vocabulary management

**And** the vocabulary I want to update exists

**When** I submit a new version request via the API and include a manual version number

**Then** the API rejects the request because version numbers are assigned automatically

**And** no new version is created

Technical Info:

- the versioning should be incremental using the same versioning library as schema management

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-17432 - The Governance Authority assigns a version to a vocabulary during publication](../README.md) (Epic)

