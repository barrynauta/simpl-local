<!--
key: SIMPL-24856
type: Epic
summary: A Participant provides audit data to the Governance Authority through their Simpl-Open agent
status: Defined
priority: Low
epic_name: A Participant provides audit data to the Governance Authority through their Simpl-Open agent
requirement_type: [Functional]
parents: [SIMPL-24476]
children: [SIMPL-29423]
created: 2026-03-05
updated: 2026-12-03
-->

# SIMPL-24856 - A Participant provides audit data to the Governance Authority through their Simpl-Open agent

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24474](../../README.md) (L1) › [SIMPL-24476](../README.md) (L2) › SIMPL-24856 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Participant provides audit data to the Governance Authority through their Simpl-Open agent**

<!-- field: description -->
## Description

**As a** Participant,

**I want to** automatically provide audit data to the Governance Authority based on the predefined aggregation rules,

**so that** the Governance Authority can receive the audit data and perform their auditing tasks.

**Acceptance Criteria:**

**Given** I am a Participant user with a role authorising auditing,

**And** I have defined an aggregation rule for a certain audit rule with a certain trigger

**And** the aggregation rules specifies:

- a link to an audit rule with a trigger condition, when a specific event appear to start the rule,
- a group of selected audit data,
- the aggregation conditions, that group the selected audit data and summarise them (by calculating statistics like averages, percentiles or trends), based on shared attributes (e.i. by user, IP address, service name, or event type), time windows, or behavioral patterns.

**When** the condition of the trigger is fulfilled

**Then** the audit data is generated based on the aggregation rule

**And** the generated audit data is made available to the Governance Authority

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24476 - A Participant provides audit data to the Governance Authority through their Simpl-Open agent](../README.md) (L2 Requirement)

**Children**

- 🔗 [SIMPL-29423 - A Participant provides audit data to the Governance Authority](Story-SIMPL-29423/README.md) (Story)

