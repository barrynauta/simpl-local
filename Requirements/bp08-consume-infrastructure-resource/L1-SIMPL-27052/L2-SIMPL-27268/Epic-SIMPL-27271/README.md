<!--
key: SIMPL-27271
type: Epic
summary: A Provider generates and sends an output message with access details to the Consumer
status: In Progress
priority: Low
epic_name: A Provider generates and sends an output message with access details to the Consumer
requirement_type: [Functional]
parents: [SIMPL-27268]
children: [SIMPL-13211, SIMPL-31383, SIMPL-33431, SIMPL-34626]
created: 2026-05-07
updated: 2026-12-03
-->

# SIMPL-27271 - A Provider generates and sends an output message with access details to the Consumer

> **Trace:** [BP08 · SIMPL-10771](../../../README.md) (L0) › [SIMPL-27052](../../README.md) (L1) › [SIMPL-27268](../README.md) (L2) › SIMPL-27271 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider generates and sends an output message with access details to the Consumer**

<!-- field: description -->
## Description

**As a** Provider

**I want to** create and send an output message to the Consumer with instructions, on how to access to the infrastructure resource

**so that** the Consumer can access and use the infrastructure resource as part of the infrastructure consumption process

**Acceptance Criteria**:

**Given** a Consumer has submitted a consumption request for an infrastructure resource

**and** the Consumer has included contact details to receive the access information

**and** the deployment script of the infrastructure resource is linked with an output template

**and** the Provider has received the infrastructure consumption request

**When** the infrastructure resource is successfully provisioned based on the deployment script

**and** the credentials and connection details required to access the infrastructure resource are generated for this Consumer

**Then** the output message is created based on the output template and the values of the parameters generated during the execution of the deployment script

**and** the output message is sent to the Consumer using the contact details provided in the request

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-27268 - A Provider creates and sends an output message with access details to the Consumer](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-13211 - Restructuring of e-mail template for provisioning status' due to post-configuration information split](Story-SIMPL-13211/README.md) (Story)
- 🔗 [SIMPL-31383 - Email notification is sent with secure credential access URL upon VM provisioning completion](Story-SIMPL-31383/README.md) (Story)
- 🔗 [SIMPL-33431 - Triggering K8S cluster provisioning with notification](Story-SIMPL-33431/README.md) (Story)
- 🔗 [SIMPL-34626 - \[Credencial Link\] Consumer receives provisioning notification email and retrieves credentials via secure single-resource portal link](Story-SIMPL-34626/README.md) (Story)

