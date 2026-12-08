<!--
key: SIMPL-29121
type: Epic
summary: A Provider defines an information point to monitor SLAs
status: Defined
priority: Low
epic_name: A Provider defines an information point to monitor SLAs
requirement_type: [Functional]
parents: [SIMPL-14736]
created: 2026-06-25
updated: 2026-12-01
-->

# SIMPL-29121 - A Provider defines an information point to monitor SLAs

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14736](../README.md) (L2) › SIMPL-29121 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider defines an information point to monitor SLAs**

<!-- field: description -->
## Description

**As a** Provider

**I want** to define an SLA information point based on the consumption logs of my resources and other relevant logs

**so that** I can include the SLA information point in the contract clause SLA

and assess whether I am providing the performance as promised in the usage contract

**Acceptance criteria:**

The Provider can define endpoints that use aggregations of consumption logs and other relevant logs to track the performance of a resource related to the performance targets from the SLA. Simpl-Open will support the Participant by providing documentation on how to create such endpoints.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14736 - A Provider adds a set of contract clauses to a new resource description](../README.md) (L2 Requirement)

