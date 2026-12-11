<!--
key: SIMPL-27246
type: Epic
summary: A Provider generates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource
status: Defined
priority: Low
epic_name: A Provider generates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource
requirement_type: [Functional]
components: [Infrastructure Management]
parents: [SIMPL-27268]
children: [SIMPL-33434]
created: 2026-05-07
updated: 2026-12-03
-->

# SIMPL-27246 - A Provider generates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-27052](../../README.md) (L1) › [SIMPL-27268](../README.md) (L2) › SIMPL-27246 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider generates and sends an output message with access details to the Consumer for a pre-provisioned infrastructure resource**

<!-- field: description -->
## Description

**As a** Provider

**I want to** automatically create and send an output message to the Consumer with instructions on how to access a pre-provisioned infrastructure resource

**so that** the Consumer can access and use the infrastructure resource as part of the infrastructure consumption process.

**Acceptance Criteria**

**Given** a Consumer has submitted a consumption request for a pre-provisioned infrastructure resource,

**and** the Consumer has included contact details to receive the access information,

**and** the infrastructure resource is linked with an output template,

**and** the Provider has received the infrastructure consumption request,

**When** the credentials and connection details required to access the infrastructure resource are generated for this Consumer,

**and** the values of the parameters for the output message are generated;

**Then** the output message is created based on the output template and the values of the parameters,

**and** the output message is sent to the Consumer using the contact details provided in the request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27268 - A Provider creates and sends an output message with access details to the Consumer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-33434 - Triggering DBaaS provisioning with notification](Story-SIMPL-33434/README.md) (Story)

