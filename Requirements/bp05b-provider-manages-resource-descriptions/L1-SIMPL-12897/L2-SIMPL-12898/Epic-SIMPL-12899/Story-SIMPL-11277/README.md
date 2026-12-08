<!--
key: SIMPL-11277
type: Story
summary: "API to provide a list of a provider's own resource descriptions"
status: Ready for DG Acceptance
priority: Low
to_integrate: "Yes"
parents: [SIMPL-12899]
created: 2025-03-17
updated: 2026-12-01
-->

# SIMPL-11277 - API to provide a list of a provider's own resource descriptions

> **Trace:** [BP05B · SIMPL-10768](../../../../README.md) (L0) › [SIMPL-12897](../../../README.md) (L1) › [SIMPL-12898](../../README.md) (L2) › [SIMPL-12899](../README.md) (Epic) › SIMPL-11277 (Story)
>
> **Story** · 🟢 **Developed** · To Integrate: **Yes**
>
> Developed means built, not necessarily released.

<!-- field: description -->
## Description

### Storycard

**As a** Provider

**I want** to receive via an API a sorted (descendingly by publication date or alphabetically by Resource type) list  of the resource descriptions summaries  which I have published

**so that** I can locate a specific resource description that I want to update.

### Acceptance criteria

**Given** I am authenticated as Provider

**and** I have a role authorising the management of Resource Descriptions

**and** there are resource descriptions published by a provider

**when** the provider requests the own resource descriptions via API

**then** a list of own resource descriptions published by the provider is returned.

**Given** I am authenticated as Provider

**and** I have a role authorising the management of Resource Descriptions

**and** there are no resource descriptions published by a provider

**when** the provider requests the own resource descriptions via API

**then** an empty list of own resource descriptions published by the provider is returned.

**Given** I am authenticated as Provider

**and** I do not have a role authorising the management of Resource Descriptions

**when** the provider requests the own resource descriptions via API

**then** message is returned that the user is not authorised.

**Given** I am authenticated as Provider

**and** there is an internal error

**when** the provider requests the own resource descriptions via API

**then** message is returned that the request cannot be fulfilled.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-12899 - A Provider consults an overview of its Resource descriptions via UI and API](../README.md) (Epic)

