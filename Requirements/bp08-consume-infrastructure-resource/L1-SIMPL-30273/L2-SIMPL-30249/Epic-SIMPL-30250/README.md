<!--
key: SIMPL-30250
type: Epic
summary: An Infrastructure Provider provides the edge resource deployment instructions to the Consumer
status: Defined
priority: Low
epic_name: An Infrastructure Provider provides the edge resource deployment instructions to the Consumer
requirement_type: [Functional]
parents: [SIMPL-30249]
created: 2026-07-16
updated: 2026-12-03
-->

# SIMPL-30250 - An Infrastructure Provider provides the edge resource deployment instructions to the Consumer

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-30273](../../README.md) (L1) › [SIMPL-30249](../README.md) (L2) › SIMPL-30250 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **An Infrastructure Provider provides the edge resource deployment instructions to the Consumer**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** generate the edge deployment instructions from the deployment script and provide them to the Consumer

**so that** the Consumer can successfully deploy and use the edge resource.

**Acceptance Criteria**

**Given** a resource description with a linked deployment script for a cloud & edge bundle

**And** the deployment script includes the delivery of deployment instructions for the edge resource

**When** the Provider receives a consumption request for this resource bundle

**Then** the edge resource deployment instructions are generated from the deployment script

**And** the deployment instructions for the edge resource are delivered to the Simpl-Open agent of the Consumer

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30249 - An Infrastructure Provider provides the edge resource deployment instructions](../README.md) (L2 Requirement)

