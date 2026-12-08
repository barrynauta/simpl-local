<!--
key: SIMPL-27244
type: Epic
summary: A Consumer submits a renewal request for infrastructure consumption
status: In Progress
priority: Low
epic_name: A Consumer submits a renewal request for infrastructure consumption
requirement_type: [Functional]
parents: [SIMPL-27242]
children: [SIMPL-36133]
created: 2026-05-07
updated: 2026-12-03
-->

# SIMPL-27244 - A Consumer submits a renewal request for infrastructure consumption

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-6098](../../README.md) (L1) › [SIMPL-27242](../README.md) (L2) › SIMPL-27244 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer submits a renewal request for infrastructure consumption**

<!-- field: description -->
## Description

**As a** Consumer,

**I want to** submit a renewal request for infrastructure consumption by providing all the contact information to receive the instructions to access the resource with the new credentials,

**so that** the Provider can process the renewal request and deliver the instructions to access the resource with the new access credentials

**Acceptance Criteria**

**Given** I am authenticated as a Consumer

**and** I am authorised to consume a resource

**and** my resource was already provisioned

**and** the access credentials I have received during my initial consumption request are deactivated

**When** I initiate a request to renew the access credentials for the infrastructure resource

**Then** I can enter the contact information and provisioned resource to receive the instructions to access the resource with the new access credentials

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27242 - A Consumer submits a renewal request for infrastructure consumption](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-36133 - \[UI\]\[integration\]\[Credencial portal\] Consumer sends a renewal Credentials request for a given infrastructure resource via Consumer Agent Credentials portal](Story-SIMPL-36133/README.md) (Story)

