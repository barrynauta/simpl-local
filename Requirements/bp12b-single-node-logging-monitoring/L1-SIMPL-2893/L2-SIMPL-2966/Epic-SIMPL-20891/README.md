<!--
key: SIMPL-20891
type: Epic
summary: "A Consumer collects logs when an application is used on the infrastructure of a Provider"
status: Defined
priority: Low
epic_name: "A Consumer collects logs when an application is used on the infrastructure of a Provider"
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-2966]
created: 2025-11-17
updated: 2026-12-01
-->

# SIMPL-20891 - A Consumer collects logs when an application is used on the infrastructure of a Provider

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2893](../../README.md) (L1) › [SIMPL-2966](../README.md) (L2) › SIMPL-20891 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Consumer collects logs when an application is used on the infrastructure of a Provider**

<!-- field: description -->
## Description

**As** a Simpl-Open Consumer,

**I want to** collect logs generated when using an application deployed on the infrastructure resources from the Provider,

**so that** I can monitor the saved application logs and analyse the usage of application for the purpose of billing, audit, contract enforcement, policy enforcement, or regulations compliance.

**Acceptance Criteria:**

**Given** I am a Consumer consuming an application resource,

**and** this application resource is deployed on a Provider's infrastructure,

**When** the application is used,

**Then** Simpl-Open collects the logs generated during the usage of that application.

The conditions for storing collected logs are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2966 - A Consumer and Provider collect logs when an application is used on the infrastructure of a Provider](../README.md) (L2 Requirement)

