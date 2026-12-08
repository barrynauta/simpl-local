<!--
key: SIMPL-18170
type: Story
summary: Create a new vocabulary via API
status: Ready for DG Acceptance
priority: Low
to_integrate: "No"
parents: [SIMPL-16592]
created: 2025-09-10
updated: 2026-12-01
-->

# SIMPL-18170 - Create a new vocabulary via API

> **Trace:** [BP02B · SIMPL-18786](../../../../README.md) (L0) › [SIMPL-15933](../../../README.md) (L1) › [SIMPL-16004](../../README.md) (L2) › [SIMPL-16592](../README.md) (Epic) › SIMPL-18170 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **No**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority

**I want** to create a new vocabulary by submitting its metadata via the API

**so that** I can automate vocabulary creation

**Acceptance Criteria**

**Given** I am authenticated as a Governance Authority with valid API credentials and authorised for vocabulary management

**When** I submit metadata and content for a new vocabulary through the API

**Then** the API validates the request

**And** if validation succeeds, returns the newly created vocabulary identifier, metadata, and initial version details

**And** the system automatically creates version `1` as the latest version with status `ACTIVE`

**And** the vocabulary is created with default vocabulary status `ACTIVE`

**Given** the vocabulary is created via API

**When** I retrieve the created vocabulary

**Then** the response includes all provided metadata and version `1` with status `ACTIVE`

**And** the vocabulary status is `ACTIVE` by default and can later be manually changed to `DEPRECATED` or back to `ACTIVE`

**Negative Scenario - Request contains invalid or incomplete vocabulary data**

**Given** I am authenticated as a Governance Authority with valid API credentials and authorised for vocabulary management

**When** I submit metadata and content for a new vocabulary through the API with invalid or incomplete data

**Then** the API rejects the request with a validation error

**And** no new vocabulary is created

Technical description:

- \[REDACTED\]
- \[https://www.figma.com/design/plnwsG2ElO7oQQWCIne7CH/Vocabulary-management\] - design
- \[REDACTED\] - Functional Description - Manage Vocabularies
- Use same persistance layer as Schema Management - Fuseki DB

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-16592 - The Governance Authority creates a new vocabulary via UI or API](../README.md) (Epic)

