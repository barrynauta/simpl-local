<!--
key: SIMPL-28901
type: Epic
summary: A Provider defines a policy information point to monitor usage policies
status: Defined
priority: Low
epic_name: A Provider defines a policy information point to monitor usage policies
requirement_type: [Functional]
parents: [SIMPL-14734]
created: 2026-06-17
updated: 2026-12-01
-->

# SIMPL-28901 - A Provider defines a policy information point to monitor usage policies

> **Trace:** [BP05B · SIMPL-10768](../../../README.md) (L0) › [SIMPL-14688](../../README.md) (L1) › [SIMPL-14734](../README.md) (L2) › SIMPL-28901 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider defines a policy information point to monitor usage policies**

<!-- field: description -->
## Description

**As a** Provider

**I want to** define a policy information point based on the consumption logs of my resources

**so that** I can include the policy information point in the usage policy

**and** assess whether the Consumer of my resource follows the usage policy by evaluating the policy constraints using the policy information point

**Acceptance criteria:**

The Provider can define endpoints that use aggregations of consumption logs to track the Consumer's use of a resource related to the usage policy constraints. Simpl-Open will support the Participant by providing documentation on how to create such endpoints.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-14734 - A Provider assigns usage policies to a new Resource description](../README.md) (L2 Requirement)

