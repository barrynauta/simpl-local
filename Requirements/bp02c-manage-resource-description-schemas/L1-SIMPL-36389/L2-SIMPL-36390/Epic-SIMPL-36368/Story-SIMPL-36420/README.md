<!--
key: SIMPL-36420
type: Story
summary: Governance Authority makes DCAT-AP baseline schemas available
status: DevTeam PBI In Progress
priority: Low
to_integrate: "Yes"
parents: [SIMPL-36368]
created: 2026-11-10
updated: 2026-12-04
-->

# SIMPL-36420 - Governance Authority makes DCAT-AP baseline schemas available

> **Trace:** [BP02C · SIMPL-18787](../../../../README.md) (L0) › [SIMPL-36389](../../../README.md) (L1) › [SIMPL-36390](../../README.md) (L2) › [SIMPL-36368](../README.md) (Epic) › SIMPL-36420 (Story)
>
> **Story** · 🟡 **In development** · To Integrate: **Yes**

<!-- field: description -->
## Description

**As a** Governance Authority,

**I want to** publish a DCAT-AP baseline schema for data, application, and infrastructure resources,

**so that** Providers can select a consistent metadata standard when describing each resource type.

#### Acceptance Criteria

##### AC1 - Select a baseline

**Given** the Governance Authority has published a DCAT-AP baseline for a resource type,

**and** it is synced to the provider

**when** a Provider starts creating a description and selects that type,

**then** the corresponding DCAT-AP baseline is listed as an available schema.

##### AC2 - Accept compatible alternatives and extensions

**Given** an alternative or extended schema satisfies existing schema validation and retains the Simpl-Open properties that are technically mandatory,

**when** the Governance Authority uploads it,

**then** it is accepted even if it omits DCAT-AP properties that are not technically mandatory for Simpl-Open.

##### AC3 - Preserve existing signed descriptions

**Given** a description was signed and published using a pre-existing schema,

**when** a new baseline becomes the default for its resource type,

**then** the description's signed content remains unchanged and its published record remains retrievable through its existing workflow.

#### Technical Scope

The three resource-specific profiles are delivered by the child tasks. This Story covers integration with Schema Manager and Vocabulary Manager, making the profiles selectable defaults, coordinating schema publication/synchronization, and keeping existing schema identifiers and signed descriptions usable. Verify baseline conformance separately against the published DCAT-AP 3.0.1 SHACL shapes and representative descriptions; runtime validation against a selected profile is not itself a DCAT-AP conformance certificate.

Add the constratin that only one description and contact point is allowed to not break existing implementation.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-36368 - DCAT-AP conformant baseline schemas for data, application and infrastructure resources](../README.md) (Epic)

