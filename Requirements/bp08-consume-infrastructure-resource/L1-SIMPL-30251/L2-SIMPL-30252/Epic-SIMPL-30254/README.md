<!--
key: SIMPL-30254
type: Epic
summary: A Consumer integrates the edge environment details in the edge resource deployment instructions received from the Infrastructure Provider
status: Defined
priority: Low
epic_name: A Consumer integrates the edge environment details in the edge resource deployment instructions received from the Infrastructure Provider
requirement_type: [Functional]
parents: [SIMPL-30252]
created: 2026-07-16
updated: 2026-12-01
-->

# SIMPL-30254 - A Consumer integrates the edge environment details in the edge resource deployment instructions received from the Infrastructure Provider

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-30251](../../README.md) (L1) › [SIMPL-30252](../README.md) (L2) › SIMPL-30254 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer integrates the edge environment details in the edge resource deployment instructions received from the Infrastructure Provider**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** finalise the edge resource deployment instructions by filling placeholders related to the edge environment details,

**So that** the edge resource can be deployed on the edge environment

**Acceptance Criteria**

**Given** a resource description with a linked deployment script for a cloud & edge bundle

**And** the deployment script includes the delivery of deployment instructions for the edge resource

**and** these instructions contain empty placeholder variables related to the edge environment details

**When** the Consumer receives the edge resource deployment instructions

**And** the Consumer integrates the edge environment details (endpoints and access credentials) in the received edge resource deployment instructions

**Then** the edge resource deployment instructions are completed and ready to be used for deploying the edge resource on the edge environment

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-30252 - A Consumer integrates the edge environment details in the edge resource deployment instructions](../README.md) (L2 Requirement)

