<!--
key: SIMPL-24225
type: Epic
summary: A consumer submits an application consumption request
status: Defined
priority: Low
epic_name: A consumer submits an application consumption request
requirement_type: [Functional]
parents: [SIMPL-25296]
created: 2026-02-19
updated: 2026-12-01
-->

# SIMPL-24225 - A consumer submits an application consumption request

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25292](../../README.md) (L1) › [SIMPL-25296](../README.md) (L2) › SIMPL-24225 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A consumer submits an application consumption request**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Consumer |
| **I want to** | submit a request for application consumption by providing all required information (contact details or destination information depending on the application consumption scenario), |
| **so that** | the Provider can process the request and deliver access details or deployment instructions accordingly |

**AC1. A Consumer provides contact information to receive access details**

| | |
| --- | --- |
| **Given** | I am authenticated as a Consumer end user |
| **and** | I am authorised to consume a resource |
| **and** | an application resource description published on the catalogue whose consumption requires receiving access details or generated credentials |
| **when** | I initiate a request to consume this application |
| **then** | I can enter the contact information to receive the access details and credentials |

**AC2. A Consumer provides destination information for deployment instructions**

| | |
| --- | --- |
| **Given** | I am authenticated as a Consumer end user |
| **and** | I am authorised to consume a resource |
| **and** | an application resource description published on the catalogue whose consumption requires receiving deployment instructions |
| **when** | I initiate a request to consume this application |
| **then** | I can enter the information needed to identify where the deployment instructions shall be delivered |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25296 - A Consumer submits a request for application consumption](../README.md) (L2 Requirement)

