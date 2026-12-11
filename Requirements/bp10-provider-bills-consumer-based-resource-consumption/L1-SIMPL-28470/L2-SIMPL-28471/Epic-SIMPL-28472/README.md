<!--
key: SIMPL-28472
type: Epic
summary: A Provider prepares and stores the billing data when triggered by the billing schedule
status: In Progress
priority: Low
epic_name: A Provider prepares and stores the billing data when triggered by the billing schedule
requirement_type: [Functional]
parents: [SIMPL-28471]
created: 2026-06-03
updated: 2026-12-03
-->

# SIMPL-28472 - A Provider prepares and stores the billing data when triggered by the billing schedule

> **Trace:** [BP10 · SIMPL-10775](../../../README.md) (L0) › [SIMPL-28470](../../README.md) (L1) › [SIMPL-28471](../README.md) (L2) › SIMPL-28472 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **A Provider prepares and stores the billing data when triggered by the billing schedule**

<!-- field: description -->
## Description

**As a** Provider

**I want to** prepare and store the following billing data in my Simpl-Open agent when triggered by the billing schedule:

- Billing data generated as per the billing schema;
- Information about the Consumer and Provider;
- Reference to the usage contract.

**So that** I keep track of the billing data of my usage contract.

**Acceptance criteria**

**Given** I am Provider

**and** I have established a usage contract

**and** the Consumer is using the resource

**When** Simpl-Open is triggered by the billing schedule

**Then** the billing data is prepared

**and** stored in my Simpl-Open agent

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-28471 - A Provider prepares and stores the billing data](../README.md) (L2 Requirement)

