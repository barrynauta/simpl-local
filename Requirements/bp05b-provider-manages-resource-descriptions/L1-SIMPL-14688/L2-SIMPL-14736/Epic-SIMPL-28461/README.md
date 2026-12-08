<!--
key: SIMPL-28461
type: Epic
summary: A Provider defines an endpoint that serves as an information point to calculate the billing data
status: Defined
priority: Low
epic_name: A Provider defines an endpoint that serves as an information point to calculate the billing data
requirement_type: [Functional]
parents: [SIMPL-14736]
created: 2026-06-03
updated: 2026-12-01
-->

# SIMPL-28461 - A Provider defines an endpoint that serves as an information point to calculate the billing data

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14736](../README.md) (L2) › SIMPL-28461 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider defines an endpoint that serves as an information point to calculate the billing data**

<!-- field: description -->
## Description

**As a** Provider

**I want to** define a billing information point based on the consumption logs of my resources and any other relevant logs

**so that** I can include the billing information point in the billing schema

and generate the billing data that needs to be made available to my billing system to create an invoice

**Acceptance criteria:**

The Provider can define endpoints that use aggregations of consumption logs and any other relevant logs to track the Consumer's use of a resource in function of the calculation of the billing data. Simpl-Open will support the Provider by providing documentation on how to create such endpoints.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14736 - A Provider adds a set of contract clauses to a new resource description](../README.md) (L2 Requirement)

