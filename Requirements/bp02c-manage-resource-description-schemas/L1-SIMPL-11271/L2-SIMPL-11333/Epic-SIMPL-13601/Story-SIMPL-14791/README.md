<!--
key: SIMPL-14791
type: Story
summary: "Governance Authority – notifying Providers about schema changes - revoked schema"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-13601]
created: 2025-06-27
updated: 2026-12-01
-->

# SIMPL-14791 - Governance Authority – notifying Providers about schema changes - revoked schema

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11271](../../../README.md) (L1) › [SIMPL-11333](../../README.md) (L2) › [SIMPL-13601](../README.md) (Epic) › SIMPL-14791 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to notify Providers about the revocation of a schema,

**so that** Providers can take action with respect to resource descriptions based on the schema.

Acceptance criteria:

**1. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I revoke a schema successfully

**Then** Simpl notifies Providers about the revocation of the schema, including information about schema identifier, timestamp, and suggested follow-up actions.

**2. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I revoke a schema

**And** the revocation is not successful

**Then** Simpl does not notify Providers about the revocation of the schema, including information about schema identifier, timestamp, and suggested follow-up actions.

**Technical Notes:**

- We want to provide the email to which to send these notifications via a configuration key within the service's values

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-13601 - Governance Authority – notifying Providers about resource description schema changes](../README.md) (Epic)

