<!--
key: SIMPL-4114
type: Epic
summary: A Participant stores logs and metrics in a common standard file format
status: Internal QA check
priority: Medium
epic_name: A Participant stores logs and metrics in a common standard file format
requirement_type: [Functional]
components: [Observability]
release: [Major Release 1.0 Q4-2024-MVP]
parents: [SIMPL-2967]
created: 2024-08-30
updated: 2026-12-01
-->

# SIMPL-4114 - A Participant stores logs and metrics in a common standard file format

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-3884](../../README.md) (L1) › [SIMPL-2967](../README.md) (L2) › SIMPL-4114 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant stores logs and metrics in a common standard file format**

<!-- field: description -->
## Description

**Storycard:**

**As** a Simpl-Open Participant,

**I want to** store any log or metric generated within my local agent in a common standard file format,

**so that** I can access my central logs repository to analyse all the saved metrics and logs about the use of my Simpl-Open agent or the consumption of a resource.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**and** a local agent is configured with the central logs repository,

**When** a log or metric of any type is generated within my local agent,

**Then** Simpl-Open stores these log and metric in the central logs repository of my local agent,

**and** Simpl-Open stores it using a common standard file format such as JSON.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2967 - A Participant stores logs and metrics in a common standard file format](../README.md) (L2 Requirement)

