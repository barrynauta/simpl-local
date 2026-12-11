<!--
key: SIMPL-21588
type: Epic
summary: A Participant logs Tier 2 transactions of their Simpl-Open agent
status: Internal QA check
priority: Low
epic_name: A Participant logs Tier 2 transactions of their Simpl-Open agent
requirement_type: [Functional]
business_process: [12_Management/Operations_of_the_Dataspace]
components: [Observability]
parents: [SIMPL-4421]
created: 2025-11-29
updated: 2026-12-01
-->

# SIMPL-21588 - A Participant logs Tier 2 transactions of their Simpl-Open agent

> **Trace:** [BP12B · SIMPL-10777](../../../README.md) (L0) › [SIMPL-2940](../../README.md) (L1) › [SIMPL-4421](../README.md) (L2) › SIMPL-21588 (Epic)
>
> **Epic** · Requirement Type: **Functional** · Business Process: **12_Management/Operations_of_the_Dataspace**
>
> Epic Name: **A Participant logs Tier 2 transactions of their Simpl-Open agent**

<!-- field: description -->
## Description

**As** a Simpl-Open Participant,

**I want to** have logged all incoming and outgoing agent-to-agent Tier 2 transactions that cross the boundary of my Simpl-Open agent,

**so that** I can monitor all agent-to-agent transactions ensuring operational transparency, compliance, and trace organisations identity for auditing and security purposes.

**Acceptance Criteria:**

**When** there is an incoming or outgoing Tier 2 transaction,

**Then** Simpl-Open logs each such Tier 2 transaction at the boundary of Participant agent, storing this information as a business log. For every Tier 2 transaction, the business log captures the following details in fields:

- Origin - reference to Simpl-Open agent Tier 2 that initiates the HTTP call.
- Destination - reference to Simpl-Open agent Tier 2 which is targeted by the HTTP call.

The conditions for storing collected logs are described in the epic SIMPL-4114.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-4421 - A Participant logs the Tier 2 transactions of their Simpl-Open agent](../README.md) (L2 Requirement)

