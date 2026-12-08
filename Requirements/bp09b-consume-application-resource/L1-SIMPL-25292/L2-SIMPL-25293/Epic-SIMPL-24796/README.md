<!--
key: SIMPL-24796
type: Epic
summary: A Consumer manages credentials lifecycle for deployment delivery
status: Defined
priority: Low
epic_name: A Consumer manages credentials lifecycle for deployment delivery
requirement_type: [Functional]
parents: [SIMPL-25293]
created: 2026-03-04
updated: 2026-12-01
-->

# SIMPL-24796 - A Consumer manages credentials lifecycle for deployment delivery

> **Trace:** [BP09B · SIMPL-10773](../../../README.md) (L0) › [SIMPL-25292](../../README.md) (L1) › [SIMPL-25293](../README.md) (L2) › SIMPL-24796 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Consumer manages credentials lifecycle for deployment delivery**

<!-- field: description -->
## Description

| | |
| --- | --- |
| **As a** | Consumer |
| **I want to** | create and remove credentials to receive the deployment instructions by an Application Provider, and manage their permissions |
| **so that** | the delivery can be performed correctly in my environment |

**AC1. A Consumer creates credentials**

| | |
| --- | --- |
| **Given** | I am authenticated as a Consumer end user |
| **and** | I have the necessary permissions to manage credentials |
| **when** | I create the credentials required to receive the deployment instructions from a specific Application Provider and define the associated access permissions |
| **then** | the credentials and their access permissions are generated and stored |

**AC2. Removed credentials cannot be used**

| | |
| --- | --- |
| **Given** | the credentials for a specific Application Provider have been removed |
| **when** | an attempt is made to use those credentials to deliver deployment instructions  |
| **then** | the attempt fails because the credentials are no longer valid |

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-25293 - A Consumer manages credentials lifecycle for deployment delivery](../README.md) (L2 Requirement)

