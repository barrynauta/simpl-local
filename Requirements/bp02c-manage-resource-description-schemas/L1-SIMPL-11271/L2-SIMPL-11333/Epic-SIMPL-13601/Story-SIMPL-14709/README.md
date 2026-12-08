<!--
key: SIMPL-14709
type: Story
summary: "Governance Authority – notifying Providers about when publishing a new schema"
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-13601]
created: 2025-06-26
updated: 2026-12-01
-->

# SIMPL-14709 - Governance Authority – notifying Providers about when publishing a new schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11271](../../../README.md) (L1) › [SIMPL-11333](../../README.md) (L2) › [SIMPL-13601](../README.md) (Epic) › SIMPL-14709 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to notify Providers when publishing a new schema

**so that** Providers can take action to align resource descriptions with the schema changes.

#### Acceptance criteria:

**1. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I publish a new schema successfully

**Then** Simpl notifies Providers with the name, title, version, description and resource type of the new schema

**And** the notification includes links for instructions how to use the new schema and follow-up actions.

**2. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I publish a new schema

**And** publishing is not successful

**Then** Simpl does not notify Providers about unsuccessful publication.

#### **Technical Info**:

- \[REDACTED\]\
  h2. **Additional Notes**:

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13601 - Governance Authority – notifying Providers about resource description schema changes](../README.md) (Epic)

