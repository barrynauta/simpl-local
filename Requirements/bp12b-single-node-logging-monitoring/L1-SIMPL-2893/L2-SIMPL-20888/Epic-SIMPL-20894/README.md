<!--
key: SIMPL-20894
type: Epic
summary: A Provider collects logs when the data resource is used on their infrastructure by a Consumer
status: In Progress
priority: Low
epic_name: A Provider collects logs when the data resource is used on their infrastructure by a Consumer
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Onboarding]
parents: [SIMPL-20888]
created: 2025-11-17
updated: 2026-12-01
-->

# SIMPL-20894 - A Provider collects logs when the data resource is used on their infrastructure by a Consumer

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2893](../../README.md) (L1) › [SIMPL-20888](../README.md) (L2) › SIMPL-20894 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Provider collects logs when the data resource is used on their infrastructure by a Consumer**

<!-- field: description -->
## Description

**As** a Simpl-Open Provider,

**I want to** collect logs generated when Consumer is using a data resource deployed on my infrastructure,

**so that** I can monitor the saved logs and analyse the  Consumer's usage of the data resource for the billing, auditing, contract enforcement, policy enforcement, and regulatory compliance.

**Acceptance Criteria:**

**Given** I am a Provider, on whose infrastructure a data resource is deployed for consumption by a Consumer,,

**When** the data resource deployed on my infrastructure is used by that Consumer,

**Then** Simpl-Open collects logs generated during the usage of that data.

The conditions for storing collected logs are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-20888 - A Consumer and Provider collect logs when an data resource is used on the infrastructure of a Provider](../README.md) (L2 Requirement)

