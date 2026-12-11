<!--
key: SIMPL-24229
type: Epic
summary: A Provider provides access to the managed application service
status: Defined
priority: Low
epic_name: A Provider provides access to the managed application service
requirement_type: [Functional]
parents: [SIMPL-25300]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24229 - A Provider provides access to the managed application service

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25298](../../README.md) (L1) › [SIMPL-25300](../README.md) (L2) › SIMPL-24229 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider provides access to the managed application service**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Provider |
| **I want to** | provide to the Consumer credentials and connection details required to access to a managed application |
| **so that** | the Consumer can access and use the managed application service as part of the application consumption process |

**AC1. A Provider provides the access details for the running application**

| | |
| --- | --- |
| **Given** | an application resource description exists for providing access to a running (managed) application service |
| **and** | a Consumer has submitted a consumption request for this application resource |
| **and** | the Consumer has included contact details to receive the access information |
| **when** | I, the Provider, receive the application consumption request |
| **then** | the credentials and connection details required to access the running application are prepared for this Consumer |
| **and** | these credentials and connection details are shared with the Consumer using the contact details provided in the request |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25300 - A Provider provides access to a managed service](../README.md) (L2 Requirement)

