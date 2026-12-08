<!--
key: SIMPL-27114
type: Epic
summary: A Provider creates and sends an output message with renewal of access details to the Consumer
status: Defined
priority: Low
epic_name: A Provider creates and sends an output message with renewal of access details to the Consumer
requirement_type: [Functional]
parents: [SIMPL-27053]
children: [SIMPL-31479]
created: 2026-05-04
updated: 2026-12-03
-->

# SIMPL-27114 - A Provider creates and sends an output message with renewal of access details to the Consumer

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-27052](../../README.md) (L1) › [SIMPL-27053](../README.md) (L2) › SIMPL-27114 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider creates and sends an output message with renewal of access details to the Consumer**

<!-- field: description -->
## Description

**As a** Provider,

**I want to** manually create and send an output message to the Consumer with instructions, on how to access to the already provisioned infrastructure resource after renewal,

**so that** the Consumer can continue accessing and using the infrastructure resource as part of the infrastructure consumption process.

**Acceptance Criteria**:

**Given** a Consumer has submitted a request to renew the access credentials for an already provisioned infrastructure resource,

**and** the Consumer has included contact details to receive the access information

**and** the related resource description is linked with an output template,

**and** the Provider has received the credential renewal request;

**When** the Provider manually creates the credentials and connection details required to access the already provisioned infrastructure resource for this Consumer,

**and** the Provider fills in the values of the parameters of the output message

**and** the Provider sends the output message to the Consumer;

**Then** the output message is sent to the Consumer using the contact details provided in the request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27053 - A Provider creates and sends an output message with renewal of access details to the Consumer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-31479 - \[UI\]\[integration\]Provider manually renews credential on Provisioned Resources and send an email output template with a credential link](Story-SIMPL-31479/README.md) (Story)

