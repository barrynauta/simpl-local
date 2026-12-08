<!--
key: SIMPL-24070
type: Epic
summary: A consumer finalise the application deployment configuration
status: Defined
priority: Low
epic_name: A consumer finalise the application deployment configuration
requirement_type: [Functional]
parents: [SIMPL-25304]
children: [SIMPL-26919]
created: 2026-02-16
updated: 2026-12-01
-->

# SIMPL-24070 - A consumer finalise the application deployment configuration

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25303](../../README.md) (L1) › [SIMPL-25304](../README.md) (L2) › SIMPL-24070 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A consumer finalise the application deployment configuration**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Consumer |
| **I want to** | finalise the application deployment instructions by filling placeholders and inserting secrets |
| **so that** | the application has the necessary credentials and configuration to run correctly in my selected environment |

**AC1. A Consumer finalise the deployment configuration**

| | |
| --- | --- |
| **Given** | that I have received the application's deployment instructions |
| **and** | these instructions contain empty placeholder variables and secret requirements,  |
| **when** | I provide values for the parameters and required secrets |
| **then** | the configuration is finalised and the environment‑specific deployment manifest is produced |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25304 - A Consumer integrates parameters and secrets in the application deployment instructions](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-26919 - \[Backend\]\[Update\] Receiving email with SSH Key documentation](Story-SIMPL-26919/README.md) (Story)

