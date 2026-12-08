<!--
key: SIMPL-27250
type: Epic
summary: A Provider creates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource
status: Defined
priority: Low
epic_name: A Provider creates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource
requirement_type: [Functional]
parents: [SIMPL-27268]
created: 2026-05-07
updated: 2026-12-04
-->

# SIMPL-27250 - A Provider creates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-27052](../../README.md) (L1) › [SIMPL-27268](../README.md) (L2) › SIMPL-27250 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider creates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** manually create and send an output message to the Consumer with instructions, on how to access a pre-provisioned infrastructure resource

**so that** the Consumer can access and use the infrastructure resource as part of the infrastructure consumption process.

**Acceptance Criteria**

**Given** a Consumer has submitted a consumption request for a pre-provisioned infrastructure resource,

**and** the Consumer has included contact details to receive the access information,

**and** the infrastructure resource is linked with an output template,

**and** the Provider has received the infrastructure consumption request,

**When** the Provider manually creates the credentials and connection details required to access the infrastructure resource for this Consumer,

**and** the Provider fills in the values of the parameters of the output message,

**and** the Provider sends the output message to the Consumer,

**Then** the output message is sent to the Consumer using the contact details provided in the request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27268 - A Provider creates and sends an output message with access details to the Consumer](../README.md) (L2 Requirement)

