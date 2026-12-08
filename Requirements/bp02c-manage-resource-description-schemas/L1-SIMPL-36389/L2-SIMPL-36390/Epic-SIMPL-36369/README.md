<!--
key: SIMPL-36369
type: Epic
summary: Automatic addition of missing default schemas at startup
status: Defined
priority: Low
epic_name: Automatic addition of missing default schemas at startup
requirement_type: [Functional]
parents: [SIMPL-36390]
children: [SIMPL-36434]
created: 2026-11-09
updated: 2026-12-01
-->

# SIMPL-36369 - Automatic addition of missing default schemas at startup

> **Trace:** [BP02C · SIMPL-18787](../../../README.md) (L0) › [SIMPL-36389](../../README.md) (L1) › [SIMPL-36390](../README.md) (L2) › SIMPL-36369 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **Automatic addition of missing default schemas at startup**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want** the default resource description schema for a resource type to be added to Schema Manager automatically at startup only if no schema for the resource type already exist,

**so that** Providers can describe data, application and infrastructure resources using the supplied DCAT-AP schemas without the Governance Authority having to upload each schema manually.

#### Acceptance Criteria

##### 1. Automatic addition of missing defaults

**Given** no schema exist for a given resource type (data, infrastructure, application)

**when** the Governance Authority Agent is deployed,

**then** the missing DCAT-AP default schema for that resource type is uploaded and validated automatically

**and** the uploaded schema is available for resource description creation of the resource type

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36390 - Simpl-Open provides DCAT-AP conformant baseline schemas](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-36434 - Default resource description schemas are available after deployment](Story-SIMPL-36434/README.md) (Story)

