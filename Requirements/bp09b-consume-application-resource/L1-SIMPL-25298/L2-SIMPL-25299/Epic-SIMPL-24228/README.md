<!--
key: SIMPL-24228
type: Epic
summary: A Provider provides access to the application code
status: Defined
priority: Low
epic_name: A Provider provides access to the application code
requirement_type: [Functional]
parents: [SIMPL-25299]
children: [SIMPL-28543]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24228 - A Provider provides access to the application code

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25298](../../README.md) (L1) › [SIMPL-25299](../README.md) (L2) › SIMPL-24228 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider provides access to the application code**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Provider |
| **I want to** | provide to the Consumer credentials and connection details required to access the application code |
| **so that** | the Consumer can retrieve the code and use it as part of the application consumption process |

**AC1. A Provider provides the access details for the application code**

| | |
| --- | --- |
| **Given** | an application resource description exists for sharing application code |
| **and** | a Consumer has submitted a consumption request for this application resource |
| **and** | the Consumer has included contact details to receive the access information |
| **when** | I, the Provider, receive the application consumption request |
| **then** | the credentials and connection details required to access the application code are prepared for this Consumer |
| **and** | these credentials and connection details are shared with the Consumer using the contact details provided in the request |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25299 - A Provider provides access to the application code](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-28543 - Trigger Dagster workflow for application code access credentials delivery](Story-SIMPL-28543/README.md) (Story)

