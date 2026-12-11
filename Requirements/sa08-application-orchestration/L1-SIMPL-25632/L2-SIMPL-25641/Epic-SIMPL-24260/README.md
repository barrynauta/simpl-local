<!--
key: SIMPL-24260
type: Epic
summary: A Provider executes the linked workflow on application consumption
status: Defined
priority: Low
epic_name: A Provider executes the linked workflow on application consumption
requirement_type: [Functional]
parents: [SIMPL-25641]
children: [SIMPL-25691]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24260 - A Provider executes the linked workflow on application consumption

> **Trace:** [SA08 · SIMPL-25627](../../../README.md) (L0) › [SIMPL-25632](../../README.md) (L1) › [SIMPL-25641](../README.md) (L2) › SIMPL-24260 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider executes the linked workflow on application consumption**

<!-- field: description -->
## Description

As a **Provider**,

I want Simpl-Open to execute the linked workflow on application consumption,

so that the process runs and delivers the expected outputs.

**AC1. Simpl‑Open automatically executes the linked workflow upon resource consumption request**

**Given** an application resource description is linked to a workflow

**When** I, the Provider, receive a request for consuming this application resource description

**Then** Simpl-Open automatically executes the linked workflow

**And** the workflow runs according to its defined logic and configurations

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25641 - A Provider executes the linked workflow on application consumption](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-25691 - Application Provider sends deployment instructions to Application Consumers via SemaphoreUI](Story-SIMPL-25691/README.md) (Story)

