<!--
key: SIMPL-22332
type: Epic
summary: A Provider accesses workflow execution logs
status: Defined
priority: Low
epic_name: A Provider accesses workflow execution logs
requirement_type: [Functional]
parents: [SIMPL-25642]
created: 2025-12-11
updated: 2026-12-01
-->

# SIMPL-22332 - A Provider accesses workflow execution logs

> **Trace:** [SA08 · SIMPL-25627](../../../README.md) (L0) › [SIMPL-25633](../../README.md) (L1) › [SIMPL-25642](../README.md) (L2) › SIMPL-22332 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider accesses workflow execution logs**

<!-- field: description -->
## Description

**As a Provider**

I want the Simpl-Open to capture, store, and make accessible detailed execution logs of workflow runs

so that I can monitor workflow execution in real time and analyse historical runs for troubleshooting and compliance.

**AC1 Real-time log availability**

**Given** an application workflow is currently running

**and** I am authenticated as Application Provider

**and** I am autorised to manage application workflows

**When** I access the workflow execution monitoring view

**Then** I can see real-time log updates including status, timestamps, and step outcomes.

**AC2 Historical log retrieval**

**Given** an application workflow has completed (successfully or with errors)

**and** I am authenticated as Application Provider

**and** I am autorised to manage application workflows

**When** I request the execution logs for a past workflow run

**Then** Simpl-Open provides complete log records including all steps, outcomes, and timestamps.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25642 - A Provider monitors workflow execution and retrieves execution logs](../README.md) (L2 Requirement)

