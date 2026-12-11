<!--
key: SIMPL-20892
type: Epic
summary: A Provider collects logs when an application is used on their infrastructure by a Consumer
status: Defined
priority: Low
epic_name: A Provider collects logs when an application is used on their infrastructure by a Consumer
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2966]
created: 2025-11-17
updated: 2026-12-03
-->

# SIMPL-20892 - A Provider collects logs when an application is used on their infrastructure by a Consumer

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2893](../../README.md) (L1) › [SIMPL-2966](../README.md) (L2) › SIMPL-20892 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Provider collects logs when an application is used on their infrastructure by a Consumer**

<!-- field: description -->
## Description

**As** a Simpl-Open Provider,

**I want to** collect logs generated when a Consumer is using an application deployed on my infrastructure,

**so that** I can monitor the saved application logs and analyse the Consumer's consumption of an application for the purpose of billing, audit, contract enforcement, policy enforcement, or regulations compliance.

**Acceptance Criteria:**

**Given** I am Provider, whose infrastructure resources are consumed by a Consumer

**When** the application deployed on my infrastructure resources is used by a Consumer,

**Then** Simpl-Open collects the logs generated during the usage of that application.

The conditions for storing collected logs are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2966 - A Consumer and Provider collect logs when an application is used on the infrastructure of a Provider](../README.md) (L2 Requirement)

