<!--
key: SIMPL-20893
type: Epic
summary: A Consumer collects logs when the data resource is used on the infrastructure of a Provider
status: Defined
priority: Low
epic_name: A Consumer collects logs when the data resource is used on the infrastructure of a Provider
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-20888]
created: 2025-11-17
updated: 2026-12-01
-->

# SIMPL-20893 - A Consumer collects logs when the data resource is used on the infrastructure of a Provider

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2893](../../README.md) (L1) › [SIMPL-20888](../README.md) (L2) › SIMPL-20893 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Consumer collects logs when the data resource is used on the infrastructure of a Provider**

<!-- field: description -->
## Description

**As** a Simpl-Open Consumer,

**I want to** collect logs generated when using a data resource deployed on the infrastructure of a Provider,

**so that** I can monitor the saved logs and analyse the usage of the data resource for billing, auditing, contract enforcement, policy enforcement, and regulations compliance.

**Acceptance Criteria:**

**Given** I am a Consumer consuming a data resource,

**and** this data resource is deployed on a Provider's infrastructure,

**When** the data resource is used,

**Then** Simpl-Open collects the logs associated with my usage of this data resource.

The conditions for storing collected logs are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20888 - A Consumer and Provider collect logs when an data resource is used on the infrastructure of a Provider](../README.md) (L2 Requirement)

