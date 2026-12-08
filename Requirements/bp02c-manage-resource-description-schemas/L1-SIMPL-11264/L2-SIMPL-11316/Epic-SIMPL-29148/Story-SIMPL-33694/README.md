<!--
key: SIMPL-33694
type: Story
summary: Governance Authority notifies Providers about schema changes only for RESOURCE schemas
status: DevTeam PBI is ready for Implementation check
priority: Low
to_integrate: "Yes"
components: [Schema Management]
parents: [SIMPL-29148]
created: 2026-09-22
updated: 2026-12-01
-->

# SIMPL-33694 - Governance Authority notifies Providers about schema changes only for RESOURCE schemas

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-11264](../../../README.md) (L1) › [SIMPL-11316](../../README.md) (L2) › [SIMPL-29148](../README.md) (Epic) › SIMPL-33694 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

**Notice:** Provider notification is already implemented. This story documents the notification behavior for `RESOURCE` schemas only. `SEARCH` schemas are out of scope and must not trigger these Provider notifications, as they are not relevant for resource creation. This Story is only about adding this distinction to the notification logic.

#### User story

**As a** Governance Authority,

**I want to** notify all Providers when a `RESOURCE` schema is published, a new version of an existing `RESOURCE` schema is published, or a `RESOURCE` schema is revoked,

**so that** Providers are aware of schema changes and can take any required action to align their resource descriptions with the applicable schema.

#### Acceptance criteria

##### 1. New schema published

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** the schema type is `RESOURCE`

**When** I successfully publish a new `RESOURCE` schema

**Then** Simpl-Open notifies all Providers about the new schema, with the name, title, version, description and resource type of the new schema

##### 2. New schema version published

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** the schema type is `RESOURCE`

**When** I successfully publish a new version of an existing `RESOURCE` schema

**Then** Simpl-Open notifies all Providers about the schema change, including the description of change, schema identifier, version (if applicable), timestamp, and any relevant instructions or links for follow-up actions via an e-mail.

##### 3. Schema revoked

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** the schema type is `RESOURCE`

**When** I successfully revoke a `RESOURCE` schema

**Then** Simpl-Open notifies all Providers about the revocation

##### 4. Failed schema lifecycle operation

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** the schema type is `RESOURCE`

**When** publishing a `RESOURCE` schema, publishing a new version of a `RESOURCE` schema, or revoking a `RESOURCE` schema is unsuccessful

**Then** Simpl-Open does not notify Providers about the schema change, including information about schema identifier, timestamp, and suggested follow-up actions.

##### 5. SEARCH schema change

**Given** I am authenticated as a Governance Authority user

**And** I have a role authorising schema management

**And** the schema type is `SEARCH`

**When** I successfully publish, update, version, or revoke a `SEARCH` schema

**Then** Simpl-Open does not notify Providers about the schema change

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-29148 - A Governance Authority provides a federated search schema](../README.md) (Epic)

