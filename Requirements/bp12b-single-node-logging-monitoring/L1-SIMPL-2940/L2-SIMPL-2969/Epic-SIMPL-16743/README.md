<!--
key: SIMPL-16743
type: Epic
summary: A Participant logs Tier 1 access attempts to their Simpl-Open agent
status: Internal QA check
priority: Low
epic_name: A Participant logs Tier 1 access attempts to their Simpl-Open agent
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
parents: [SIMPL-2969]
created: 2025-08-06
updated: 2026-12-01
-->

# SIMPL-16743 - A Participant logs Tier 1 access attempts to their Simpl-Open agent

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2940](../../README.md) (L1) › [SIMPL-2969](../README.md) (L2) › SIMPL-16743 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant logs Tier 1 access attempts to their Simpl-Open agent**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want** to have logged all Tier 1 access attempts through the UI or API by an end user to my Simpl-Open agent functionalities,

**so that** I can monitor all these access attempts.

**Acceptance Criteria:**

**When** there is an attempt to access, through the UI or API, the Tier 1 of the Simpl-Open agent,

**Then** Simpl-Open logs the Tier1 access attempt in the central logs repository, storing this information as a business log. For every Tier 1 transaction, the business log captures the following details in fields:

- Message origin - reference to the end-user Tier 1 that initiates the HTTP call, indicates which application or service initiated the Tier 1 transaction.
- Message user - identifier of the individual who triggered the action, indicates which end‑user performed something that caused the Tier 1 service to send the request.
- Message destination - \*\* reference to the end-user Tier 1 which is targeted by the HTTP call, indicates an application or a service that is being targeted by the Tier 1 transaction.

The conditions for storing collected logs are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-2969 - A Participant logs the Tier 1 access attempts to their Simpl-Open agent](../README.md) (L2 Requirement)

