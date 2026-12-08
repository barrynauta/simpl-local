<!--
key: SIMPL-24852
type: Epic
summary: The Governance Authority requests audit data from Participants for ad-hoc audits
status: In Progress
priority: Low
epic_name: The Governance Authority requests audit data from Participants for ad-hoc audits
requirement_type: [Functional]
parents: [SIMPL-24473]
created: 2026-03-05
updated: 2026-12-01
-->

# SIMPL-24852 - The Governance Authority requests audit data from Participants for ad-hoc audits

> **Trace:** [BP12D · SIMPL-10779](../../../README.md) (L0) › [SIMPL-24472](../../README.md) (L1) › [SIMPL-24473](../README.md) (L2) › SIMPL-24852 (Epic)
>
> **Epic** · Requirement Type: **Functional**
>
> Epic Name: **The Governance Authority requests audit data from Participants for ad-hoc audits**

<!-- field: description -->
## Description

**As the** Governance Authority,

**I want to** request audit data from Participants for ad-hoc audits by communicating:

- The purpose and description of the ad-hoc audit request;
- The information that the Participants must share in the context of the audit request.

**so that** specific compliance concerns, anomalies, or risk indicators can be formally investigated and assessed.

**Acceptance Criteria:**

**Given** I am authenticated as a Governance Authority user with a role authorising ad-hoc auditing,

**When** I request audit data from Participants for ad-hoc audits,

**Then** the targeted Participant receives a notification with;

- The purpose and description of the ad-hoc audit request;
- The information that the Participants must share in the context of the audit request.

---

<!-- field: relations -->
## Relations

**Parent**

- 🔗 [SIMPL-24473 - The Governance Authority requests audit data from Participants for ad-hoc audits](../README.md) (L2 Requirement)

