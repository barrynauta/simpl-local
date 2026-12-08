<!--
key: SIMPL-13364
type: Story
summary: Governance Authority - retrieving details of a schema version via API
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-12881]
created: 2025-05-15
updated: 2026-12-01
-->

# SIMPL-13364 - Governance Authority - retrieving details of a schema version via API

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11209](../../../README.md) (L1) › [SIMPL-11315](../../README.md) (L2) › [SIMPL-12881](../README.md) (Epic) › SIMPL-13364 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority User

**I want to** retrieve the content for a specific version of a schema via a version-specific API

**so that** I can review that version of the schema and consider further actions.

**Acceptance Criteria**

**Positive Scenario:**

- **Given** I am an authenticated Governance Authority user,
- **And** a specific version of a schema (e.g. *1.1.0*) has been published,
- **When** I request the content of this specific version of the schema,
- **Then** Simpl shall answer with 200 OK HTTP status
- **And** provide the full schema content corresponding to version *1.1.0*.

**Negative Scenario 1:**

- **Given** I am an authenticated Governance Authority user,
- **And** a specific version of a schema (e.g. *9.9.9*) has not been published,
- **When** I request the content of this specific version of the schema,
- **Then** Simpl shall answer with 404 Not Found HTTP status
- **And** does not provide schema content.

**Negative Scenario 2:**

- **Given** I am an authenticated Governance Authority user,
- **And** a schema with a specific name has not been published,
- **When** I request the content of a version of this specific schema,
- **Then** Simpl shall answer with 404 Not Found HTTP status
- **And** does not provide schema content.

Technical Documentation:

- \[REDACTED\]
- \[REDACTED\]

Notes:

As this is not a REST API we don't need an API Definition task for it:

- we don't need versioning (it's the schemas that are versioned)
- we don't need any custom headers or request params that would involve having a REST API

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12881 - Governance Authority - retrieving details of a schema via UI and API](../README.md) (Epic)

