<!--
key: SIMPL-24230
type: Epic
summary: A Provider makes the deployment instructions available to the Consumer
status: Defined
priority: Low
epic_name: A Provider makes the deployment instructions available to the Consumer
requirement_type: [Functional]
parents: [SIMPL-25302]
created: 2026-02-19
updated: 2026-12-03
-->

# SIMPL-24230 - A Provider makes the deployment instructions available to the Consumer

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25301](../../README.md) (L1) › [SIMPL-25302](../README.md) (L2) › SIMPL-24230 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider makes the deployment instructions available to the Consumer**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Provider |
| **I want to** | make the application deployment instructions available to the Consumer by using the information they supplied in the application consumption request |
| **so that** | the Consumer can access the instructions in the environment designated for deploying the application resource |

**AC1. A Provider provides the deployment instructions to the Consumer**

| | |
| --- | --- |
| **Given** | an application resource description with an attached workflow for the preparation and delivery of deployment instructions  |
| **when** | the provider receives a consumption request for this application resource |
| **and** | the Consumer has provided in the request the information on where to deliver these instructions, along with the credentials to access this location |
| **then** | the workflow is triggered using the information provided by the Consumer |
| **and** | the workflow prepares the deployment instructions |
| **and** | the deployment instructions are delivered on the location and with the credentials provided by the Consumer |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25302 - A Provider makes the deployment instructions available to a Consumer](../README.md) (L2 Requirement)

