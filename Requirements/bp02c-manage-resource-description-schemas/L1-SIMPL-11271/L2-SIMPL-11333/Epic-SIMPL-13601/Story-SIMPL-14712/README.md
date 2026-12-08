<!--
key: SIMPL-14712
type: Story
summary: "Governance Authority – notifying Providers about schema changes - new version of the schema"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-13601]
created: 2025-06-26
updated: 2026-12-01
-->

# SIMPL-14712 - Governance Authority – notifying Providers about schema changes - new version of the schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11271](../../../README.md) (L1) › [SIMPL-11333](../../README.md) (L2) › [SIMPL-13601](../README.md) (Epic) › SIMPL-14712 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to notify Providers about the publication of a new version of an existing schema via e-mail

**so that** Providers can take action to align resource descriptions with the schema changes.

Acceptance criteria:

**1. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I publish a new version of an existing schema successfully

**Then** Simpl notifies Providers about the change including the description of change, schema identifier, version (if applicable), timestamp, and any relevant instructions or links for follow-up actions via an e-mail.

**2. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I publish a new version of an existing schema

**And** publishing is not successful

**Then** Simpl does not notify Providers about changes via an e-mail.

Negative scenario:

**Given** I am a Governance Authority user without a valid authentication token granting the \`GA_SCHEMA_ADMIN\` role

**When** I submit a new version of an existing schema

**Then** Simpl responds with a \`403 Forbidden\` HTTP status

**And** Simpl does not notify Providers about a new version of the schema via an e-mail.

**Technical Notes:**

- We want to provide the email to which to send these notifications via a configuration key within the service's values

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13601 - Governance Authority – notifying Providers about resource description schema changes](../README.md) (Epic)

