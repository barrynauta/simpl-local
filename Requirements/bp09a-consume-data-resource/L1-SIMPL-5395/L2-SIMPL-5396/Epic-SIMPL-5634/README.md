<!--
key: SIMPL-5634
type: Epic
summary: A consumer submits a data consumption request via UI and API
status: Defined
priority: Low
epic_name: A consumer submits a data consumption request via UI and API
requirement_type: [Functional]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-5396]
children: [SIMPL-6778]
created: 2024-10-03
updated: 2026-12-03
-->

# SIMPL-5634 - A consumer submits a data consumption request via UI and API

> **Trace:** [BP09A · SIMPL-10772](../../../README.md) (L0) › [SIMPL-5395](../../README.md) (L1) › [SIMPL-5396](../README.md) (L2) › SIMPL-5634 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A consumer submits a data consumption request via UI and API**

<!-- field: description -->
## Description

**As a** Consumer,

**I want** to submit a request for data consumption via UI or API, by providing the resource destination based on the resource address template that is valid for the resource sharing method selected by the Provider

**so that** I can get the resource at the destination of my choice, aligned with the sharing method of the Provider.

**Acceptance Criteria**

**Given** I am authenticated as a Consumer

**And** I have an active usage contract for a data resource

**When** I initiate a request to consume the data resource

**Then** I can enter the data resource destination using the resource address template valid for the Provider's resource sharing method

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-5396 - A Consumer submits a request for data consumption](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-6778 - UI for requesting a resource via the search client](Story-SIMPL-6778/README.md) (Story)

