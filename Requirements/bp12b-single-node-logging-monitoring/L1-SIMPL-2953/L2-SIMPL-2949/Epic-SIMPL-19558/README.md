<!--
key: SIMPL-19558
type: Epic
summary: A Participant logs business actions when they are performed
status: Internal QA check
priority: Low
epic_name: A Participant logs business actions when they are performed
requirement_type: [Functional]
components: [Observability]
parents: [SIMPL-2949]
created: 2025-10-15
updated: 2026-12-01
-->

# SIMPL-19558 - A Participant logs business actions when they are performed

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2953](../../README.md) (L1) › [SIMPL-2949](../README.md) (L2) › SIMPL-19558 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant logs business actions when they are performed**

<!-- field: description -->
## Description

**Storycard:**

**As** a Participant,

**I want to** have business actions, identified in the configurable list, logged when they are performed,

**so that** I can monitor the business actions for the purpose of auditing, troubleshooting, and analysing performed business operations.

**Acceptance Criteria:**

**Given** I am authenticated and authorised as Simpl-Open Participant,

**and** a configurable reference list of business actions, corresponding to the steps from business processes, is maintained,

**When** I perform a business action that is identified in the configurable list of business actions,

**Then** Simpl-Open logs at least the following information about business actions:

- Timestamp
- Actor performing the business action
- Actor being targeted by the business action (if applicable)
- Action performed
- Extra information: Content will be defined for specific types of business actions, when relevant.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2949 - A Participant logs business actions when they are performed](../README.md) (L2 Requirement)

