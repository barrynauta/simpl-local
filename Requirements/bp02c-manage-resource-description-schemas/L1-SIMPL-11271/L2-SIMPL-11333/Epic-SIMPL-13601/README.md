<!--
key: SIMPL-13601
type: Epic
summary: "Governance Authority – notifying Providers about resource description schema changes"
status: Defined
priority: Low
epic_name: "Governance Authority – notifying Providers about resource description schema changes"
requirement_type: [Functional]
business_process: [2_Setup_of_ID/Trust_Catalogues_and_Vocabulary]
components: [Schema Management]
parents: [SIMPL-11333]
children: [SIMPL-14709, SIMPL-14712, SIMPL-14791]
created: 2025-05-26
updated: 2026-12-01
-->

# SIMPL-13601 - Governance Authority – notifying Providers about resource description schema changes

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-11271](../../README.md) (L1) › [SIMPL-11333](../README.md) (L2) › SIMPL-13601 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **2_Setup_of_ID/Trust_Catalogues_and_Vocabulary**
>
> Epic Name: **Governance Authority – notifying Providers about resource description schema changes**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** to notify Providers about schema changes such as the publishing of a new resource description schema, the publishing a new version of an existing resource description schema, or the revocation of a resource description schema,

**so that** Providers can take action to align resource descriptions with the schema changes.

Acceptance criteria:

**1. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I publish a new resource description schema, or a new version of an existing resource description schema, or I revoke a resource description schema successfully

**Then** Simpl-Open notifies Providers about the change including the description of change, schema identifier, version (if applicable), timestamp, and any relevant instructions or links for follow-up actions.

**2. Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**When** I publish a new resource description schema, a new version of an existing resource description schema, or I revoke a resource description schema

**And** publishing or revocation is not successful

**Then** Simpl does not notify Providers about changes.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-11333 - Governance Authority – notifying Providers about schema changes](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-14709 - Governance Authority – notifying Providers about when publishing a new schema](Story-SIMPL-14709/README.md) (Story)
- 🔗 [SIMPL-14712 - Governance Authority – notifying Providers about schema changes - new version of the schema](Story-SIMPL-14712/README.md) (Story)
- 🔗 [SIMPL-14791 - Governance Authority – notifying Providers about schema changes - revoked schema](Story-SIMPL-14791/README.md) (Story)

